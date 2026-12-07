package com.hospital.management.service;

import com.hospital.management.dto.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.hospital.management.service.PharmacyMasterService.*;

@Service
public class PharmacyBillingService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final Set<String> VALID_ENCOUNTER_TYPES = Set.of("OP", "IP");

    private final PharmacySaleRepository saleRepository;
    private final PharmacySaleItemRepository saleItemRepository;
    private final MedicineMasterRepository medicineRepository;
    private final MedicineStockBatchRepository batchRepository;
    private final PatientRepository patientRepository;
    private final IpAdmissionRepository ipAdmissionRepository;
    private final MedicationOrderRepository medicationOrderRepository;
    private final IpDailyRoundNoteRepository roundNoteRepository;
    private final IpDischargeSummaryRepository dischargeSummaryRepository;
    private final IpBillingService ipBillingService;
    private final PharmacyInventoryService inventoryService;
    private final PharmacyMasterService masterService;

    public PharmacyBillingService(
        PharmacySaleRepository saleRepository,
        PharmacySaleItemRepository saleItemRepository,
        MedicineMasterRepository medicineRepository,
        MedicineStockBatchRepository batchRepository,
        PatientRepository patientRepository,
        IpAdmissionRepository ipAdmissionRepository,
        MedicationOrderRepository medicationOrderRepository,
        IpDailyRoundNoteRepository roundNoteRepository,
        IpDischargeSummaryRepository dischargeSummaryRepository,
        IpBillingService ipBillingService,
        PharmacyInventoryService inventoryService,
        PharmacyMasterService masterService
    ) {
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.patientRepository = patientRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
        this.medicationOrderRepository = medicationOrderRepository;
        this.roundNoteRepository = roundNoteRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.ipBillingService = ipBillingService;
        this.inventoryService = inventoryService;
        this.masterService = masterService;
    }

    @Transactional
    public PharmacySaleResponse createSale(PharmacySaleRequest req) {
        String encounterType = req.encounterType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_ENCOUNTER_TYPES.contains(encounterType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP; walk-in dispensing is not allowed");
        }

        LocalDate today = LocalDate.now();
        LocalDate billDate = req.billDate() == null ? today : req.billDate();

        Patient patient = null;
        IpAdmission admission = null;
        String pmrn = trimToNull(req.pmrn());
        String opid = trimToNull(req.opid());
        String ipid = trimToNull(req.ipid());
        String customerName = trimToNull(req.customerName());
        String customerMobile = trimToNull(req.customerMobile());
        String doctorName = trimToNull(req.doctorName());

        if ("IP".equals(encounterType)) {
            final String requestedIpid = ipid;
            if (requestedIpid == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID is required for IP pharmacy issue");
            }
            admission = ipAdmissionRepository.findByIpidWithPatient(requestedIpid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + requestedIpid));
            if ("DISCHARGED".equalsIgnoreCase(admission.getStatus())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot post pharmacy charges to a discharged IP admission; bill as OP visit instead."
                );
            }
            patient = admission.getPatient();
            ipid = admission.getIpid();
            pmrn = admission.getPmrn();
            opid = admission.getOpid();
            if (customerName == null) customerName = formatPatientName(patient);
            if (customerMobile == null) customerMobile = patient.getMobileNumber();
            if (doctorName == null) doctorName = admission.getDoctor();
        } else {
            patient = resolveOpPatient(req.patientId(), pmrn);
            if (patient == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Registered OP patient (PMRN / Patient ID) is required; walk-in dispensing is disabled"
                );
            }
            pmrn = patient.getPmrn();
            if (opid == null) opid = patient.getOpid();
            if (customerName == null) customerName = formatPatientName(patient);
            if (customerMobile == null) customerMobile = patient.getMobileNumber();
            if (doctorName == null) doctorName = patient.getDoctor();
        }

        String billNo = generateBillNo(billDate);
        PharmacySale sale = new PharmacySale();
        sale.setBillNo(billNo);
        sale.setEncounterType(encounterType);
        sale.setPatient(patient);
        sale.setPmrn(pmrn);
        sale.setOpid(opid);
        sale.setIpid(ipid);
        sale.setCustomerName(customerName);
        sale.setCustomerMobile(customerMobile);
        sale.setDoctorName(doctorName);
        sale.setBillDate(billDate);
        sale.setPaymentMode("IP".equals(encounterType) ? "IP_CREDIT" : defaultIfBlank(req.paymentMode(), "CASH").toUpperCase(Locale.ROOT));
        sale.setRemarks(trimToNull(req.remarks()));
        sale.setStatus("DRAFT");
        PharmacySale savedSale = saleRepository.save(sale);

        List<PharmacySaleItem> savedItems = new ArrayList<>();
        BigDecimal grossTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        String movementType = "IP".equals(encounterType) ? "IP_ISSUE" : "OP_SALE";

        for (PharmacySaleRequest.Line line : req.items()) {
            MedicineMaster med = medicineRepository.findById(line.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + line.medicineId()));
            if (!med.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medicine is inactive: " + med.getName());
            }

            List<BatchAllocation> allocations = allocateStock(med, line.batchId(), line.quantity(), today);
            for (BatchAllocation alloc : allocations) {
                MedicineStockBatch batch = alloc.batch();
                int qty = alloc.qty();
                batch.setAvailableQty(batch.getAvailableQty() - qty);
                batchRepository.save(batch);

                inventoryService.recordMovement(
                    med,
                    batch,
                    movementType,
                    -qty,
                    batch.getAvailableQty(),
                    billNo,
                    customerName
                );

                BigDecimal unitPrice = scale2(
                    line.unitPrice() != null
                        ? line.unitPrice()
                        : (batch.getSaleRate() != null && batch.getSaleRate().signum() > 0 ? batch.getSaleRate() : med.getDefaultSaleRate())
                );
                BigDecimal gstPct = scale2(line.gstPercent() != null ? line.gstPercent() : batch.getGstPercent());
                BigDecimal lineGross = scale2(unitPrice.multiply(BigDecimal.valueOf(qty)));
                BigDecimal lineTax = scale2(lineGross.multiply(gstPct).divide(HUNDRED, 2, RoundingMode.HALF_UP));
                BigDecimal lineTotal = scale2(lineGross.add(lineTax));

                grossTotal = grossTotal.add(lineGross);
                taxTotal = taxTotal.add(lineTax);

                PharmacySaleItem item = new PharmacySaleItem();
                item.setSale(savedSale);
                item.setMedicine(med);
                item.setBatch(batch);
                item.setMedicineName(med.getName());
                item.setBatchNo(batch.getBatchNo());
                item.setExpiryDate(batch.getExpiryDate());
                item.setQuantity(qty);
                item.setReturnedQty(0);
                item.setUnitPrice(unitPrice);
                item.setGstPercent(gstPct);
                item.setTaxAmount(lineTax);
                item.setLineTotal(lineTotal);

                if (admission != null) {
                    Long chargeId = postPharmacyIpCharge(admission.getId(), med, batch.getBatchNo(), qty, lineTotal);
                    item.setBilledIpChargeId(chargeId);
                }

                savedItems.add(saleItemRepository.save(item));
            }
        }

        BigDecimal totalBeforeDiscount = scale2(grossTotal.add(taxTotal));
        BigDecimal discount = scale2(req.discountAmount());
        if (discount.compareTo(totalBeforeDiscount) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Discount cannot exceed bill total");
        }
        BigDecimal netAmount = scale2(totalBeforeDiscount.subtract(discount));

        BigDecimal paidAmount;
        BigDecimal dueAmount;
        String status;
        if ("IP".equals(encounterType)) {
            paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            dueAmount = netAmount;
            status = "BILLED_TO_IP";
        } else {
            paidAmount = req.paidAmount() == null ? netAmount : scale2(req.paidAmount());
            if (paidAmount.compareTo(netAmount) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed net bill amount");
            }
            dueAmount = scale2(netAmount.subtract(paidAmount));
            if (dueAmount.compareTo(BigDecimal.ZERO) == 0) {
                status = "PAID";
            } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
                status = "PARTIAL";
            } else {
                status = "DUE";
            }
        }

        savedSale.setGrossAmount(scale2(grossTotal));
        savedSale.setDiscountAmount(discount);
        savedSale.setTaxAmount(scale2(taxTotal));
        savedSale.setNetAmount(netAmount);
        savedSale.setPaidAmount(paidAmount);
        savedSale.setDueAmount(dueAmount);
        savedSale.setStatus(status);
        savedSale = saleRepository.save(savedSale);

        return toSaleResponse(savedSale, savedItems);
    }

    @Transactional
    public PharmacySaleResponse collectPayment(Long saleId, PharmacyPaymentRequest req) {
        PharmacySale sale = saleRepository.findById(saleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy bill not found"));
        if ("IP".equalsIgnoreCase(sale.getEncounterType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP pharmacy dues must be settled in IP Billing");
        }
        if ("CANCELLED".equalsIgnoreCase(sale.getStatus()) || "RETURNED".equalsIgnoreCase(sale.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot collect payment on a cancelled or returned bill");
        }
        BigDecimal amount = scale2(req.amount());
        if (amount.compareTo(sale.getDueAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds due amount (" + sale.getDueAmount() + ")");
        }

        BigDecimal newPaid = scale2(sale.getPaidAmount().add(amount));
        BigDecimal newDue = scale2(sale.getNetAmount().subtract(newPaid));
        sale.setPaidAmount(newPaid);
        sale.setDueAmount(newDue);
        if (trimToNull(req.paymentMode()) != null) {
            sale.setPaymentMode(req.paymentMode().trim().toUpperCase(Locale.ROOT));
        }
        sale.setStatus(newDue.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL");
        if (trimToNull(req.remarks()) != null) {
            String base = sale.getRemarks() == null ? "" : sale.getRemarks() + " | ";
            sale.setRemarks(base + req.remarks().trim());
        }
        PharmacySale saved = saleRepository.save(sale);
        return toSaleResponse(saved, saleItemRepository.findBySaleId(saved.getId()));
    }

    @Transactional
    public PharmacySaleResponse returnItems(Long saleId, PharmacyReturnRequest req) {
        PharmacySale sale = saleRepository.findById(saleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy bill not found"));
        if ("CANCELLED".equalsIgnoreCase(sale.getStatus()) || "RETURNED".equalsIgnoreCase(sale.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bill is already returned or cancelled");
        }

        List<PharmacySaleItem> items = saleItemRepository.findBySaleId(saleId);
        Map<Long, PharmacySaleItem> itemMap = items.stream()
            .collect(Collectors.toMap(PharmacySaleItem::getId, it -> it));

        IpAdmission admission = "IP".equalsIgnoreCase(sale.getEncounterType()) && sale.getIpid() != null
            ? ipAdmissionRepository.findByIpidWithPatient(sale.getIpid()).orElse(null)
            : null;

        for (PharmacyReturnRequest.Item rItem : req.items()) {
            PharmacySaleItem saleItem = itemMap.get(rItem.saleItemId());
            if (saleItem == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale item not found in bill: " + rItem.saleItemId());
            }
            int returnable = saleItem.getQuantity() - saleItem.getReturnedQty();
            if (rItem.returnQty() > returnable) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Return quantity exceeds returnable qty (" + returnable + ") for " + saleItem.getMedicineName()
                );
            }

            saleItem.setReturnedQty(saleItem.getReturnedQty() + rItem.returnQty());
            MedicineStockBatch batch = saleItem.getBatch();
            batch.setAvailableQty(batch.getAvailableQty() + rItem.returnQty());
            batchRepository.save(batch);

            inventoryService.recordMovement(
                saleItem.getMedicine(),
                batch,
                "RETURN_IN",
                rItem.returnQty(),
                batch.getAvailableQty(),
                sale.getBillNo(),
                defaultIfBlank(req.remarks(), "Pharmacy sales return")
            );

            if (saleItem.getBilledIpChargeId() != null) {
                try {
                    ipBillingService.cancelCharge(saleItem.getBilledIpChargeId());
                } catch (Exception ex) {
                    throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Unable to reverse IP billing charge: " + ex.getMessage()
                    );
                }
                int remainingQty = saleItem.getQuantity() - saleItem.getReturnedQty();
                if (remainingQty > 0 && admission != null) {
                    BigDecimal remGross = saleItem.getUnitPrice().multiply(BigDecimal.valueOf(remainingQty));
                    BigDecimal remTax = scale2(remGross.multiply(saleItem.getGstPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP));
                    BigDecimal remTotal = scale2(remGross.add(remTax));
                    Long newChargeId = postPharmacyIpCharge(
                        admission.getId(),
                        saleItem.getMedicine(),
                        saleItem.getBatchNo(),
                        remainingQty,
                        remTotal
                    );
                    saleItem.setBilledIpChargeId(newChargeId);
                } else {
                    saleItem.setBilledIpChargeId(null);
                }
            }
            saleItemRepository.save(saleItem);
        }

        recalculateSaleAfterReturn(sale, items, trimToNull(req.remarks()));
        PharmacySale saved = saleRepository.save(sale);
        return toSaleResponse(saved, items);
    }

    @Transactional(readOnly = true)
    public PharmacyIpContextResponse getIpContext(String ipid) {
        IpAdmission admission = ipAdmissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
        Patient patient = admission.getPatient();

        List<PharmacyIpContextResponse.MarOrderSummary> marOrders = medicationOrderRepository
            .search(admission.getIpid(), null, null)
            .stream()
            .filter(o -> !"STOPPED".equalsIgnoreCase(o.getStatus()) && !"COMPLETED".equalsIgnoreCase(o.getStatus()))
            .map(o -> new PharmacyIpContextResponse.MarOrderSummary(
                o.getId(),
                o.getOrderCode(),
                o.getDrugName(),
                o.getDose(),
                o.getRoute(),
                o.getFrequency(),
                o.getScheduleTimes(),
                o.getOrderedByDoctor(),
                o.getStartDate(),
                o.getEndDate(),
                o.getInstructions(),
                o.getStatus()
            ))
            .toList();

        List<PharmacyIpContextResponse.RoundMedicationNote> roundMeds = roundNoteRepository
            .search(admission.getIpid(), null)
            .stream()
            .filter(r -> trimToNull(r.getMedications()) != null)
            .map(r -> new PharmacyIpContextResponse.RoundMedicationNote(
                r.getId(),
                r.getRoundCode(),
                r.getRoundDateTime(),
                r.getRoundType(),
                r.getDoctorName(),
                r.getMedications()
            ))
            .toList();

        List<PharmacySale> sales = saleRepository.findByIpidOrderByDesc(admission.getIpid());
        List<PharmacySaleResponse> saleResponses = hydrateSaleResponses(sales);
        BigDecimal totalIpBilled = sales.stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()) && !"RETURNED".equalsIgnoreCase(s.getStatus()))
            .map(PharmacySale::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Optional<IpDischargeSummary> dsOpt = dischargeSummaryRepository.findByIpidWithAdmission(admission.getIpid());
        return new PharmacyIpContextResponse(
            admission.getId(),
            admission.getIpid(),
            admission.getPmrn(),
            formatPatientName(patient),
            patient.getMobileNumber(),
            admission.getWardName(),
            admission.getBedNumber(),
            admission.getDoctor(),
            admission.getStatus(),
            dsOpt.map(IpDischargeSummary::getSummaryCode).orElse(null),
            dsOpt.map(IpDischargeSummary::getStatus).orElse(null),
            dsOpt.map(IpDischargeSummary::isPharmacyCleared).orElse(false),
            scale2(totalIpBilled),
            marOrders,
            roundMeds,
            saleResponses
        );
    }

    @Transactional
    public PharmacyIpContextResponse setDischargePharmacyCleared(String ipid, boolean cleared) {
        IpDischargeSummary ds = dischargeSummaryRepository.findByIpidWithAdmission(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Discharge summary draft not created yet for IPID " + ipid + ". Create discharge summary draft first."
            ));
        if ("FINALIZED".equalsIgnoreCase(ds.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot modify clearance on a finalized discharge summary");
        }
        ds.setPharmacyCleared(cleared);
        dischargeSummaryRepository.save(ds);
        return getIpContext(ipid);
    }

    @Transactional(readOnly = true)
    public PharmacySaleResponse getSale(Long id) {
        PharmacySale sale = saleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy bill not found"));
        return toSaleResponse(sale, saleItemRepository.findBySaleId(sale.getId()));
    }

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacySaleResponse> searchSales(
        String q,
        String encounterType,
        String status,
        LocalDate fromDate,
        LocalDate toDate,
        int page,
        int size
    ) {
        List<PharmacySale> sales = saleRepository.search(
            trimToNull(q),
            trimToNull(encounterType),
            trimToNull(status),
            fromDate,
            toDate
        );
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int total = sales.size();
        int fromIndex = safePage * safeSize;
        List<PharmacySale> slice = fromIndex >= total ? List.of() : sales.subList(fromIndex, Math.min(fromIndex + safeSize, total));
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        return new LabPageResponse<>(hydrateSaleResponses(slice), safePage, safeSize, total, totalPages);
    }

    @Transactional(readOnly = true)
    public PharmacyReportResponse getReport(LocalDate fromDate, LocalDate toDate) {
        LocalDate effectiveTo = toDate == null ? LocalDate.now() : toDate;
        LocalDate effectiveFrom = fromDate == null ? effectiveTo.minusDays(30) : fromDate;

        List<PharmacySale> sales = saleRepository.search(null, null, null, effectiveFrom, effectiveTo)
            .stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .toList();
        List<PharmacySaleResponse> saleResponses = hydrateSaleResponses(sales);

        long opBills = sales.stream().filter(s -> "OP".equalsIgnoreCase(s.getEncounterType())).count();
        long ipIssues = sales.stream().filter(s -> "IP".equalsIgnoreCase(s.getEncounterType())).count();

        BigDecimal grossTotal = sales.stream().map(PharmacySale::getGrossAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountTotal = sales.stream().map(PharmacySale::getDiscountAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxTotal = sales.stream().map(PharmacySale::getTaxAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netTotal = sales.stream().map(PharmacySale::getNetAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paidTotal = sales.stream().map(PharmacySale::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueTotal = sales.stream().map(PharmacySale::getDueAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<BigDecimal, BigDecimal[]> gstBuckets = new TreeMap<>();
        for (PharmacySaleResponse sale : saleResponses) {
            if ("RETURNED".equalsIgnoreCase(sale.status())) continue;
            for (PharmacySaleResponse.ItemResponse item : sale.items()) {
                int activeQty = Math.max(0, item.quantity() - item.returnedQty());
                if (activeQty == 0) continue;
                BigDecimal pct = scale2(item.gstPercent());
                BigDecimal taxable = scale2(item.unitPrice().multiply(BigDecimal.valueOf(activeQty)));
                BigDecimal tax = scale2(taxable.multiply(pct).divide(HUNDRED, 2, RoundingMode.HALF_UP));
                BigDecimal[] acc = gstBuckets.computeIfAbsent(pct, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                acc[0] = acc[0].add(taxable);
                acc[1] = acc[1].add(tax);
            }
        }

        List<PharmacyReportResponse.GstSlabRow> gstSummary = gstBuckets.entrySet().stream()
            .map(e -> new PharmacyReportResponse.GstSlabRow(
                e.getKey(),
                scale2(e.getValue()[0]),
                scale2(e.getValue()[1]),
                scale2(e.getValue()[0].add(e.getValue()[1]))
            ))
            .toList();

        List<MedicineMasterResponse> lowStockMeds = masterService.listMedicines(null, null, true).stream()
            .filter(MedicineMasterResponse::lowStock)
            .toList();
        List<MedicineStockBatchResponse> expiringBatches = batchRepository
            .findExpiringOrExpired(LocalDate.now().plusDays(90))
            .stream()
            .map(b -> inventoryService.toBatchResponse(b, LocalDate.now()))
            .toList();

        return new PharmacyReportResponse(
            effectiveFrom,
            effectiveTo,
            sales.size(),
            opBills,
            ipIssues,
            scale2(grossTotal),
            scale2(discountTotal),
            scale2(taxTotal),
            scale2(netTotal),
            scale2(paidTotal),
            scale2(dueTotal),
            gstSummary,
            saleResponses,
            lowStockMeds,
            expiringBatches
        );
    }

    private List<BatchAllocation> allocateStock(MedicineMaster med, Long explicitBatchId, int requestedQty, LocalDate today) {
        if (explicitBatchId != null) {
            MedicineStockBatch batch = batchRepository.findById(explicitBatchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selected batch not found"));
            if (!batch.getMedicine().getId().equals(med.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected batch does not belong to " + med.getName());
            }
            if (!batch.isActive() || batch.getExpiryDate().isBefore(today)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected batch " + batch.getBatchNo() + " is expired or inactive");
            }
            if (batch.getAvailableQty() < requestedQty) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock in batch " + batch.getBatchNo() + " (available: " + batch.getAvailableQty() + ")"
                );
            }
            return List.of(new BatchAllocation(batch, requestedQty));
        }

        List<MedicineStockBatch> fefoBatches = batchRepository.findFefoAvailableBatches(med.getId(), today);
        int totalAvail = fefoBatches.stream().mapToInt(MedicineStockBatch::getAvailableQty).sum();
        if (totalAvail < requestedQty) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Insufficient non-expired stock for " + med.getName() + " (available: " + totalAvail + ", requested: " + requestedQty + ")"
            );
        }

        List<BatchAllocation> allocations = new ArrayList<>();
        int remaining = requestedQty;
        for (MedicineStockBatch batch : fefoBatches) {
            if (remaining <= 0) break;
            int take = Math.min(remaining, batch.getAvailableQty());
            allocations.add(new BatchAllocation(batch, take));
            remaining -= take;
        }
        return allocations;
    }

    private Long postPharmacyIpCharge(Long admissionId, MedicineMaster med, String batchNo, int qty, BigDecimal lineTotal) {
        IpBillingLedgerResponse ledger = ipBillingService.postCharge(new IpChargeRequest(
            admissionId,
            null,
            med.getName() + " [Batch " + batchNo + " x " + qty + "]",
            med.getItemCode(),
            "PHARMACY",
            1,
            lineTotal,
            BigDecimal.ZERO,
            "PHARMACY",
            null,
            "NORMAL"
        ));
        if (ledger != null && ledger.charges() != null && !ledger.charges().isEmpty()) {
            return ledger.charges().get(0).id();
        }
        return null;
    }

    private void recalculateSaleAfterReturn(PharmacySale sale, List<PharmacySaleItem> items, String returnRemarks) {
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        boolean allReturned = true;

        for (PharmacySaleItem item : items) {
            int activeQty = Math.max(0, item.getQuantity() - item.getReturnedQty());
            if (activeQty > 0) {
                allReturned = false;
                BigDecimal lineGross = item.getUnitPrice().multiply(BigDecimal.valueOf(activeQty));
                BigDecimal lineTax = scale2(lineGross.multiply(item.getGstPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP));
                gross = gross.add(lineGross);
                tax = tax.add(lineTax);
            }
        }

        BigDecimal totalBeforeDiscount = scale2(gross.add(tax));
        BigDecimal effectiveDiscount = sale.getDiscountAmount().compareTo(totalBeforeDiscount) > 0
            ? totalBeforeDiscount
            : sale.getDiscountAmount();
        BigDecimal net = scale2(totalBeforeDiscount.subtract(effectiveDiscount));

        sale.setGrossAmount(scale2(gross));
        sale.setTaxAmount(scale2(tax));
        sale.setDiscountAmount(scale2(effectiveDiscount));
        sale.setNetAmount(net);

        if (allReturned) {
            sale.setStatus("RETURNED");
            sale.setDueAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            if (sale.getPaidAmount().compareTo(net) > 0) {
                sale.setPaidAmount(net);
            }
        } else if ("IP".equalsIgnoreCase(sale.getEncounterType())) {
            sale.setDueAmount(net);
            sale.setStatus("BILLED_TO_IP");
        } else {
            if (sale.getPaidAmount().compareTo(net) > 0) {
                sale.setPaidAmount(net);
            }
            BigDecimal due = scale2(net.subtract(sale.getPaidAmount()));
            sale.setDueAmount(due);
            if (due.compareTo(BigDecimal.ZERO) == 0) {
                sale.setStatus("PAID");
            } else if (sale.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                sale.setStatus("PARTIAL");
            } else {
                sale.setStatus("DUE");
            }
        }

        if (returnRemarks != null) {
            String base = sale.getRemarks() == null ? "" : sale.getRemarks() + " | ";
            sale.setRemarks(base + "Return: " + returnRemarks);
        }
    }

    private Patient resolveOpPatient(Long patientId, String pmrn) {
        if (patientId != null) {
            return patientRepository.findById(patientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        }
        if (pmrn != null) {
            return patientRepository.search(pmrn).stream()
                .filter(p -> pmrn.equalsIgnoreCase(p.getPmrn()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found for PMRN: " + pmrn));
        }
        return null;
    }

    private String generateBillNo(LocalDate billDate) {
        String datePart = billDate.format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "PHM-" + datePart + "-";
        int seq = saleRepository.findMaxBillNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (Exception ex) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", seq);
        while (saleRepository.existsByBillNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private List<PharmacySaleResponse> hydrateSaleResponses(List<PharmacySale> sales) {
        if (sales.isEmpty()) return List.of();
        List<Long> ids = sales.stream().map(PharmacySale::getId).toList();
        Map<Long, List<PharmacySaleItem>> itemsBySale = saleItemRepository.findBySaleIds(ids).stream()
            .collect(Collectors.groupingBy(i -> i.getSale().getId()));
        return sales.stream()
            .map(s -> toSaleResponse(s, itemsBySale.getOrDefault(s.getId(), List.of())))
            .toList();
    }

    private PharmacySaleResponse toSaleResponse(PharmacySale s, List<PharmacySaleItem> items) {
        List<PharmacySaleResponse.ItemResponse> itemDtos = items.stream()
            .map(i -> new PharmacySaleResponse.ItemResponse(
                i.getId(),
                i.getMedicine().getId(),
                i.getMedicine().getItemCode(),
                i.getMedicineName(),
                i.getBatch().getId(),
                i.getBatchNo(),
                i.getExpiryDate(),
                i.getQuantity(),
                i.getReturnedQty(),
                scale2(i.getUnitPrice()),
                scale2(i.getGstPercent()),
                scale2(i.getTaxAmount()),
                scale2(i.getLineTotal()),
                i.getBilledIpChargeId()
            ))
            .toList();

        return new PharmacySaleResponse(
            s.getId(),
            s.getBillNo(),
            s.getEncounterType(),
            s.getPatient() != null ? s.getPatient().getId() : null,
            s.getPmrn(),
            s.getOpid(),
            s.getIpid(),
            s.getCustomerName(),
            s.getCustomerMobile(),
            s.getDoctorName(),
            s.getBillDate(),
            scale2(s.getGrossAmount()),
            scale2(s.getDiscountAmount()),
            scale2(s.getTaxAmount()),
            scale2(s.getNetAmount()),
            scale2(s.getPaidAmount()),
            scale2(s.getDueAmount()),
            s.getPaymentMode(),
            s.getStatus(),
            s.getRemarks(),
            s.getCreatedAt(),
            s.getCreatedBy(),
            itemDtos
        );
    }

    private String formatPatientName(Patient p) {
        if (p == null) return null;
        return java.util.stream.Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    private record BatchAllocation(MedicineStockBatch batch, int qty) {}
}
