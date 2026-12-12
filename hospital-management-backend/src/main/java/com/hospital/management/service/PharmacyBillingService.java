package com.hospital.management.service;

import com.hospital.management.dto.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.hospital.management.service.PharmacyMasterService.*;

@Service
public class PharmacyBillingService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final Set<String> VALID_ENCOUNTER_TYPES = Set.of("OP", "IP");
    private static final Set<String> VALID_ADVANCE_TYPES = Set.of("ADVANCE", "REFUND");

    private final PharmacySaleRepository saleRepository;
    private final PharmacySaleItemRepository saleItemRepository;
    private final PharmacyIpAdvanceRepository ipAdvanceRepository;
    private final PharmacyPaymentRepository paymentRepository;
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
    private OpClinicalConsultationRepository opClinicalConsultationRepository;
    private IpDischargeSummaryService dischargeSummaryService;

    public PharmacyBillingService(
        PharmacySaleRepository saleRepository,
        PharmacySaleItemRepository saleItemRepository,
        PharmacyIpAdvanceRepository ipAdvanceRepository,
        PharmacyPaymentRepository paymentRepository,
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
        this.ipAdvanceRepository = ipAdvanceRepository;
        this.paymentRepository = paymentRepository;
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

    @Autowired(required = false)
    public void setOpClinicalConsultationRepository(OpClinicalConsultationRepository opClinicalConsultationRepository) {
        this.opClinicalConsultationRepository = opClinicalConsultationRepository;
    }

    @Autowired(required = false)
    public void setDischargeSummaryService(IpDischargeSummaryService dischargeSummaryService) {
        this.dischargeSummaryService = dischargeSummaryService;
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
                    "Registered OP patient (UHID / Patient ID) is required; walk-in dispensing is disabled"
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
        sale.setPaymentMode(defaultIfBlank(req.paymentMode(), "CASH").toUpperCase(Locale.ROOT));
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
                item.setBilledIpChargeId(null);

                savedItems.add(saleItemRepository.save(item));
            }
        }

        BigDecimal totalBeforeDiscount = roundRupee(grossTotal.add(taxTotal));
        BigDecimal discount = roundRupee(req.discountAmount());
        if (discount.compareTo(totalBeforeDiscount) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Discount cannot exceed bill total");
        }
        BigDecimal netAmount = roundRupee(totalBeforeDiscount.subtract(discount).max(BigDecimal.ZERO));

        BigDecimal advanceAdjusted = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal paidAmount;
        if ("IP".equals(encounterType)) {
            BigDecimal availableAdvance = roundRupee(computeAvailableIpAdvance(ipid));
            if (req.advanceAmount() != null) {
                advanceAdjusted = roundRupee(req.advanceAmount());
                if (advanceAdjusted.compareTo(availableAdvance) > 0) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Requested advance adjustment (" + advanceAdjusted + ") exceeds available IP Pharmacy advance (" + availableAdvance + ")"
                    );
                }
                if (advanceAdjusted.compareTo(netAmount) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advance adjustment cannot exceed net bill amount");
                }
            } else if (Boolean.TRUE.equals(req.applyAdvance())) {
                advanceAdjusted = availableAdvance.min(netAmount);
            }

            BigDecimal remainingAfterAdvance = roundRupee(netAmount.subtract(advanceAdjusted).max(BigDecimal.ZERO));
            paidAmount = req.paidAmount() == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : roundRupee(req.paidAmount());
            if (paidAmount.compareTo(remainingAfterAdvance) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed remaining payable after advance");
            }
            if (paidAmount.compareTo(BigDecimal.ZERO) == 0 && advanceAdjusted.compareTo(BigDecimal.ZERO) > 0) {
                savedSale.setPaymentMode("ADVANCE_ADJ");
            }
        } else {
            String opMode = savedSale.getPaymentMode();
            if ("FREE".equals(opMode) || "AAROGYASRI".equals(opMode)) {
                paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else if ("CREDIT".equals(opMode)) {
                paidAmount = req.paidAmount() == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : roundRupee(req.paidAmount());
                if (paidAmount.compareTo(netAmount) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed net bill amount");
                }
            } else {
                paidAmount = req.paidAmount() == null ? netAmount : roundRupee(req.paidAmount());
                if (paidAmount.compareTo(netAmount) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed net bill amount");
                }
            }
        }

        boolean isOpWaivedMode = "OP".equals(encounterType)
            && ("FREE".equals(savedSale.getPaymentMode()) || "AAROGYASRI".equals(savedSale.getPaymentMode()));
        BigDecimal dueAmount = isOpWaivedMode
            ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            : roundRupee(netAmount.subtract(advanceAdjusted).subtract(paidAmount).max(BigDecimal.ZERO));
        String status;
        if (isOpWaivedMode || dueAmount.compareTo(BigDecimal.ZERO) == 0) {
            status = "PAID";
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0 || advanceAdjusted.compareTo(BigDecimal.ZERO) > 0) {
            status = "PARTIAL";
        } else {
            status = "DUE";
        }

        savedSale.setGrossAmount(scale2(grossTotal));
        savedSale.setDiscountAmount(discount);
        savedSale.setTaxAmount(scale2(taxTotal));
        savedSale.setNetAmount(netAmount);
        savedSale.setPaidAmount(paidAmount);
        savedSale.setAdvanceAdjusted(advanceAdjusted);
        savedSale.setDueAmount(dueAmount);
        savedSale.setStatus(status);
        savedSale = saleRepository.save(savedSale);

        if (advanceAdjusted.compareTo(BigDecimal.ZERO) > 0) {
            recordSalePayment(savedSale, advanceAdjusted, "ADVANCE_ADJ", "Adjusted from IP Pharmacy Advance at billing");
        }
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            recordSalePayment(savedSale, paidAmount, savedSale.getPaymentMode(), "Collected at billing");
        }

        return toSaleResponse(savedSale, savedItems);
    }

    @Transactional
    public PharmacySaleResponse collectPayment(Long saleId, PharmacyPaymentRequest req) {
        PharmacySale sale = saleRepository.findById(saleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy bill not found"));
        if ("CANCELLED".equalsIgnoreCase(sale.getStatus()) || "RETURNED".equalsIgnoreCase(sale.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot collect payment on a cancelled or returned bill");
        }
        BigDecimal amount = roundRupee(req.amount());
        if (amount.compareTo(sale.getDueAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds due amount (" + sale.getDueAmount() + ")");
        }

        String mode = defaultIfBlank(req.paymentMode(), "CASH").toUpperCase(Locale.ROOT);
        if ("ADVANCE_ADJ".equals(mode)) {
            if (!"IP".equalsIgnoreCase(sale.getEncounterType()) || trimToNull(sale.getIpid()) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advance adjustment is only supported for IP pharmacy bills");
            }
            BigDecimal availableAdvance = roundRupee(computeAvailableIpAdvance(sale.getIpid()));
            if (amount.compareTo(availableAdvance) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Advance adjustment exceeds available IP Pharmacy advance (" + availableAdvance + ")"
                );
            }
            sale.setAdvanceAdjusted(roundRupee(sale.getAdvanceAdjusted().add(amount)));
        } else {
            sale.setPaidAmount(roundRupee(sale.getPaidAmount().add(amount)));
            sale.setPaymentMode(mode);
        }

        BigDecimal newDue = roundRupee(
            sale.getNetAmount()
                .subtract(sale.getAdvanceAdjusted())
                .subtract(sale.getPaidAmount())
                .max(BigDecimal.ZERO)
        );
        sale.setDueAmount(newDue);
        sale.setStatus(newDue.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL");
        if (trimToNull(req.remarks()) != null) {
            String base = sale.getRemarks() == null ? "" : sale.getRemarks() + " | ";
            sale.setRemarks(base + req.remarks().trim());
        }
        PharmacySale saved = saleRepository.save(sale);
        recordSalePayment(saved, amount, mode, defaultIfBlank(req.remarks(), "Due collection"));
        return toSaleResponse(saved, saleItemRepository.findBySaleId(saved.getId()));
    }

    @Transactional
    public PharmacySaleResponse returnItems(Long saleId, PharmacyReturnRequest req) {
        PharmacySale sale = saleRepository.findById(saleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy bill not found"));
        if ("CANCELLED".equalsIgnoreCase(sale.getStatus()) || "RETURNED".equalsIgnoreCase(sale.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bill is already returned or cancelled");
        }
        String returnReason = trimToNull(req.remarks());
        if (returnReason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Return reason is required");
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

    @Transactional
    public PharmacyIpAdvanceResponse recordIpAdvance(PharmacyIpAdvanceRequest req) {
        IpAdmission admission = ipAdmissionRepository.findByIpidWithPatient(req.ipid().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + req.ipid()));
        if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot record pharmacy advance for a cancelled admission");
        }
        String entryType = defaultIfBlank(req.entryType(), "ADVANCE").toUpperCase(Locale.ROOT);
        if (!VALID_ADVANCE_TYPES.contains(entryType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid entryType: " + entryType);
        }
        if ("ADVANCE".equals(entryType) && "DISCHARGED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot collect new IP pharmacy advance after discharge");
        }

        BigDecimal amount = roundRupee(req.amount());
        if ("REFUND".equals(entryType)) {
            BigDecimal available = roundRupee(computeAvailableIpAdvance(admission.getIpid()));
            if (amount.compareTo(available) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Refund exceeds available IP pharmacy advance (" + available + ")"
                );
            }
        }

        PharmacyIpAdvance adv = new PharmacyIpAdvance();
        adv.setReceiptNo(generateAdvanceReceiptNo(LocalDate.now()));
        adv.setIpAdmission(admission);
        adv.setIpid(admission.getIpid());
        adv.setPatient(admission.getPatient());
        adv.setAmount(amount);
        adv.setPaymentMode(defaultIfBlank(req.paymentMode(), "CASH").toUpperCase(Locale.ROOT));
        adv.setEntryType(entryType);
        adv.setReferenceNo(trimToNull(req.referenceNo()));
        adv.setRemarks(trimToNull(req.remarks()));
        adv.setReceivedAt(LocalDateTime.now());
        PharmacyIpAdvance saved = ipAdvanceRepository.save(adv);
        return toAdvanceResponse(saved);
    }

    @Transactional
    public PharmacyIpAdvanceResponse cancelIpAdvance(Long advanceId) {
        PharmacyIpAdvance adv = ipAdvanceRepository.findById(advanceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP pharmacy advance not found"));
        if (adv.isCancelled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advance entry is already cancelled");
        }
        if ("ADVANCE".equalsIgnoreCase(adv.getEntryType())) {
            BigDecimal availableAfter = computeAvailableIpAdvance(adv.getIpid()).subtract(adv.getAmount());
            if (availableAfter.compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot cancel advance that has already been adjusted against bills or refunded"
                );
            }
        }
        adv.setCancelled(true);
        return toAdvanceResponse(ipAdvanceRepository.save(adv));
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

        IpFinancialSnapshot snap = buildIpFinancialSnapshot(admission.getIpid());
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
            snap.netTotal(),
            snap.totalAdvanceCollected(),
            snap.totalAdvanceRefunded(),
            snap.totalAdvanceAdjusted(),
            snap.availableAdvanceBalance(),
            snap.totalDirectPaid(),
            snap.totalDueBalance(),
            marOrders,
            roundMeds,
            snap.bills(),
            snap.advances(),
            snap.payments()
        );
    }

    @Transactional(readOnly = true)
    public PharmacyIpSummaryBillResponse getIpSummaryBill(String ipid) {
        IpAdmission admission = ipAdmissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
        Patient patient = admission.getPatient();
        IpFinancialSnapshot snap = buildIpFinancialSnapshot(admission.getIpid());

        List<PharmacyIpSummaryBillResponse.SummaryLineItem> consolidatedItems = new ArrayList<>();
        for (PharmacySaleResponse bill : snap.bills()) {
            if ("CANCELLED".equalsIgnoreCase(bill.status()) || "RETURNED".equalsIgnoreCase(bill.status())) continue;
            for (PharmacySaleResponse.ItemResponse item : bill.items()) {
                int netQty = Math.max(0, item.quantity() - item.returnedQty());
                if (netQty <= 0) continue;
                BigDecimal lineGross = scale2(item.unitPrice().multiply(BigDecimal.valueOf(netQty)));
                BigDecimal lineTax = scale2(lineGross.multiply(item.gstPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP));
                BigDecimal lineTotal = scale2(lineGross.add(lineTax));
                consolidatedItems.add(new PharmacyIpSummaryBillResponse.SummaryLineItem(
                    bill.billNo(),
                    bill.billDate(),
                    item.itemCode(),
                    item.medicineName(),
                    item.batchNo(),
                    item.expiryDate(),
                    netQty,
                    item.unitPrice(),
                    item.gstPercent(),
                    lineTax,
                    lineTotal
                ));
            }
        }

        return new PharmacyIpSummaryBillResponse(
            admission.getId(),
            admission.getIpid(),
            admission.getPmrn(),
            formatPatientName(patient),
            patient.getMobileNumber(),
            admission.getWardName(),
            admission.getBedNumber(),
            admission.getDoctor(),
            admission.getStatus(),
            admission.getAdmitDateTime(),
            snap.activeBillsCount(),
            snap.grossTotal(),
            snap.discountTotal(),
            snap.taxTotal(),
            snap.netTotal(),
            snap.totalAdvanceCollected(),
            snap.totalAdvanceRefunded(),
            snap.totalAdvanceAdjusted(),
            snap.availableAdvanceBalance(),
            snap.totalDirectPaid(),
            snap.totalDueBalance(),
            snap.availableAdvanceBalance(),
            consolidatedItems,
            snap.bills(),
            snap.advances(),
            snap.payments()
        );
    }

    @Transactional
    public PharmacyIpSummaryBillResponse settleIpSummaryDues(PharmacyIpSettleRequest req) {
        IpAdmission admission = ipAdmissionRepository.findByIpidWithPatient(req.ipid().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + req.ipid()));

        List<PharmacySale> openBills = saleRepository.findOpenDueByIpidOrderByAsc(admission.getIpid());
        BigDecimal totalDue = openBills.stream()
            .map(PharmacySale::getDueAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No pending IP pharmacy dues to settle");
        }

        BigDecimal advancePool = req.useAvailableAdvance()
            ? roundRupee(computeAvailableIpAdvance(admission.getIpid()))
            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal cashPool = req.cashAmount() == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : roundRupee(req.cashAmount());
        if (advancePool.add(cashPool).compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a cash/UPI/card amount or enable available advance adjustment");
        }

        BigDecimal maxCashAllowed = roundRupee(totalDue.subtract(advancePool.min(totalDue)).max(BigDecimal.ZERO));
        if (cashPool.compareTo(maxCashAllowed) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Settlement payment (" + cashPool + ") exceeds remaining balance after advance (" + maxCashAllowed + ")"
            );
        }

        String mode = defaultIfBlank(req.paymentMode(), "CASH").toUpperCase(Locale.ROOT);
        String note = defaultIfBlank(req.remarks(), "IP pharmacy summary settlement");

        for (PharmacySale bill : openBills) {
            BigDecimal billDue = scale2(bill.getDueAmount());
            if (billDue.compareTo(BigDecimal.ZERO) <= 0) continue;

            if (advancePool.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal advUsed = advancePool.min(billDue);
                bill.setAdvanceAdjusted(scale2(bill.getAdvanceAdjusted().add(advUsed)));
                billDue = scale2(billDue.subtract(advUsed));
                advancePool = scale2(advancePool.subtract(advUsed));
                recordSalePayment(bill, advUsed, "ADVANCE_ADJ", note + " (Advance Adjusted)");
            }

            if (billDue.compareTo(BigDecimal.ZERO) > 0 && cashPool.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal cashUsed = cashPool.min(billDue);
                bill.setPaidAmount(scale2(bill.getPaidAmount().add(cashUsed)));
                bill.setPaymentMode(mode);
                billDue = scale2(billDue.subtract(cashUsed));
                cashPool = scale2(cashPool.subtract(cashUsed));
                recordSalePayment(bill, cashUsed, mode, note);
            }

            bill.setDueAmount(billDue);
            bill.setStatus(billDue.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL");
            saleRepository.save(bill);

            if (advancePool.compareTo(BigDecimal.ZERO) == 0 && cashPool.compareTo(BigDecimal.ZERO) == 0) {
                break;
            }
        }

        return getIpSummaryBill(admission.getIpid());
    }

    @Transactional
    public PharmacyIpContextResponse setDischargePharmacyCleared(String ipid, boolean cleared) {
        IpAdmission admission = ipAdmissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));

        if (cleared) {
            IpFinancialSnapshot snap = buildIpFinancialSnapshot(admission.getIpid());
            if (snap.totalDueBalance().compareTo(BigDecimal.ZERO) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pending IP Pharmacy due ₹" + scale2(snap.totalDueBalance()) + " must be collected before closing Pharmacy billing."
                );
            }
        }

        if (dischargeSummaryService != null) {
            dischargeSummaryService.syncPharmacyClearance(admission, cleared);
        } else {
            IpDischargeSummary ds = dischargeSummaryRepository.findByIpidWithAdmission(admission.getIpid())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Discharge summary draft not created yet for IPID " + ipid + ". Create discharge summary draft first."
                ));
            if ("FINALIZED".equalsIgnoreCase(ds.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot modify clearance on a finalized discharge summary");
            }
            ds.setPharmacyCleared(cleared);
            ds.setStatus(ds.isNursingCleared() && ds.isBillingCleared() && ds.isPharmacyCleared() ? "READY_FOR_DISCHARGE" : "DRAFT");
            dischargeSummaryRepository.save(ds);
        }
        return getIpContext(admission.getIpid());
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
        BigDecimal paidTotal = sales.stream()
            .map(s -> scale2(s.getPaidAmount()).add(scale2(s.getAdvanceAdjusted())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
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

        BigDecimal totalBeforeDiscount = roundRupee(gross.add(tax));
        BigDecimal effectiveDiscount = sale.getDiscountAmount().compareTo(totalBeforeDiscount) > 0
            ? totalBeforeDiscount
            : roundRupee(sale.getDiscountAmount());
        BigDecimal net = roundRupee(totalBeforeDiscount.subtract(effectiveDiscount).max(BigDecimal.ZERO));

        sale.setGrossAmount(scale2(gross));
        sale.setTaxAmount(scale2(tax));
        sale.setDiscountAmount(effectiveDiscount);
        sale.setNetAmount(net);

        if (allReturned) {
            sale.setStatus("RETURNED");
            sale.setDueAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            sale.setAdvanceAdjusted(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            if (sale.getPaidAmount().compareTo(net) > 0) {
                sale.setPaidAmount(net);
            }
        } else {
            BigDecimal totalSettled = scale2(sale.getAdvanceAdjusted()).add(scale2(sale.getPaidAmount()));
            if (totalSettled.compareTo(net) > 0) {
                BigDecimal excess = scale2(totalSettled.subtract(net));
                BigDecimal advReduce = scale2(sale.getAdvanceAdjusted()).min(excess);
                sale.setAdvanceAdjusted(scale2(sale.getAdvanceAdjusted().subtract(advReduce)));
                BigDecimal remAfterAdv = scale2(net.subtract(sale.getAdvanceAdjusted()).max(BigDecimal.ZERO));
                if (sale.getPaidAmount().compareTo(remAfterAdv) > 0) {
                    sale.setPaidAmount(remAfterAdv);
                }
            }
            BigDecimal due = scale2(
                net.subtract(scale2(sale.getAdvanceAdjusted())).subtract(scale2(sale.getPaidAmount())).max(BigDecimal.ZERO)
            );
            sale.setDueAmount(due);
            if (due.compareTo(BigDecimal.ZERO) == 0) {
                sale.setStatus("PAID");
            } else if (sale.getPaidAmount().compareTo(BigDecimal.ZERO) > 0 || sale.getAdvanceAdjusted().compareTo(BigDecimal.ZERO) > 0) {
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found for UHID: " + pmrn));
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
            scale2(s.getAdvanceAdjusted()),
            scale2(s.getDueAmount()),
            s.getPaymentMode(),
            s.getStatus(),
            s.getRemarks(),
            s.getCreatedAt(),
            s.getCreatedBy(),
            itemDtos
        );
    }

    private BigDecimal computeAvailableIpAdvance(String ipid) {
        List<PharmacyIpAdvance> advances = ipAdvanceRepository.findByIpidOrderByDesc(ipid);
        List<PharmacySale> sales = saleRepository.findByIpidOrderByDesc(ipid);

        BigDecimal collected = advances.stream()
            .filter(a -> !a.isCancelled() && "ADVANCE".equalsIgnoreCase(a.getEntryType()))
            .map(PharmacyIpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunded = advances.stream()
            .filter(a -> !a.isCancelled() && "REFUND".equalsIgnoreCase(a.getEntryType()))
            .map(PharmacyIpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal adjusted = sales.stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .map(s -> scale2(s.getAdvanceAdjusted()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return scale2(collected.subtract(refunded).subtract(adjusted).max(BigDecimal.ZERO));
    }

    private IpFinancialSnapshot buildIpFinancialSnapshot(String ipid) {
        List<PharmacySale> sales = saleRepository.findByIpidOrderByDesc(ipid);
        List<PharmacySaleResponse> billDtos = hydrateSaleResponses(sales);
        List<PharmacyIpAdvance> advRows = ipAdvanceRepository.findByIpidOrderByDesc(ipid);
        List<PharmacyIpAdvanceResponse> advDtos = advRows.stream().map(this::toAdvanceResponse).toList();
        List<PharmacyPaymentResponse> payDtos = paymentRepository.findByIpidOrderByDesc(ipid).stream()
            .map(this::toPaymentResponse)
            .toList();

        List<PharmacySale> activeSales = sales.stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()) && !"RETURNED".equalsIgnoreCase(s.getStatus()))
            .toList();

        BigDecimal grossTotal = activeSales.stream().map(PharmacySale::getGrossAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountTotal = activeSales.stream().map(PharmacySale::getDiscountAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxTotal = activeSales.stream().map(PharmacySale::getTaxAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netTotal = activeSales.stream().map(PharmacySale::getNetAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal directPaid = activeSales.stream().map(PharmacySale::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueTotal = activeSales.stream().map(PharmacySale::getDueAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAdvanceAdjusted = sales.stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .map(s -> scale2(s.getAdvanceAdjusted()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAdvanceCollected = advRows.stream()
            .filter(a -> !a.isCancelled() && "ADVANCE".equalsIgnoreCase(a.getEntryType()))
            .map(PharmacyIpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAdvanceRefunded = advRows.stream()
            .filter(a -> !a.isCancelled() && "REFUND".equalsIgnoreCase(a.getEntryType()))
            .map(PharmacyIpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal availableAdvance = totalAdvanceCollected
            .subtract(totalAdvanceRefunded)
            .subtract(totalAdvanceAdjusted)
            .max(BigDecimal.ZERO);

        return new IpFinancialSnapshot(
            activeSales.size(),
            scale2(grossTotal),
            scale2(discountTotal),
            scale2(taxTotal),
            scale2(netTotal),
            scale2(totalAdvanceCollected),
            scale2(totalAdvanceRefunded),
            scale2(totalAdvanceAdjusted),
            scale2(availableAdvance),
            scale2(directPaid),
            scale2(dueTotal),
            billDtos,
            advDtos,
            payDtos
        );
    }

    private void recordSalePayment(PharmacySale sale, BigDecimal amount, String paymentMode, String remarks) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        PharmacyPayment payment = new PharmacyPayment();
        payment.setReceiptNo(generatePaymentReceiptNo(LocalDate.now()));
        payment.setSale(sale);
        payment.setIpid(sale.getIpid());
        payment.setAmount(scale2(amount));
        payment.setPaymentMode(defaultIfBlank(paymentMode, "CASH").toUpperCase(Locale.ROOT));
        payment.setRemarks(trimToNull(remarks));
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);
    }

    private String generateAdvanceReceiptNo(LocalDate date) {
        String prefix = "PHA-" + date.format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        int seq = ipAdvanceRepository.findMaxReceiptNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (Exception ex) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", seq);
        while (ipAdvanceRepository.existsByReceiptNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private String generatePaymentReceiptNo(LocalDate date) {
        String prefix = "PHP-" + date.format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        int seq = paymentRepository.findMaxReceiptNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (Exception ex) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", seq);
        while (paymentRepository.existsByReceiptNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private PharmacyIpAdvanceResponse toAdvanceResponse(PharmacyIpAdvance a) {
        return new PharmacyIpAdvanceResponse(
            a.getId(),
            a.getReceiptNo(),
            a.getIpid(),
            a.getPatient() != null ? a.getPatient().getPmrn() : null,
            formatPatientName(a.getPatient()),
            scale2(a.getAmount()),
            a.getPaymentMode(),
            a.getEntryType(),
            a.getReferenceNo(),
            a.getRemarks(),
            a.getReceivedAt(),
            a.isCancelled(),
            a.getCreatedBy()
        );
    }

    @Transactional(readOnly = true)
    public List<OpPharmacyPrescriptionResponse> getOpPrescriptionsForBilling(String opid, String pmrn, Long patientId) {
        if (opClinicalConsultationRepository == null) {
            return List.of();
        }
        String normOpid = trimToNull(opid);
        String normPmrn = trimToNull(pmrn);
        if (normOpid == null && normPmrn == null && patientId == null) {
            return List.of();
        }

        List<OpClinicalConsultation> consults = opClinicalConsultationRepository.findWithPrescriptionsByPatientOrOpid(
            normOpid, normPmrn, patientId
        );
        if (consults.isEmpty()) {
            return List.of();
        }

        List<MedicineMasterResponse> activeMeds = masterService.listMedicines(null, null, true);
        Map<Long, MedicineMasterResponse> medsById = new HashMap<>();
        Map<String, MedicineMasterResponse> medsByName = new HashMap<>();
        for (MedicineMasterResponse m : activeMeds) {
            medsById.put(m.id(), m);
            if (m.name() != null) {
                medsByName.putIfAbsent(m.name().trim().toLowerCase(Locale.ROOT), m);
            }
        }

        List<OpPharmacyPrescriptionResponse> result = new ArrayList<>();
        for (OpClinicalConsultation oc : consults) {
            if (oc.getPrescriptions() == null || oc.getPrescriptions().isEmpty()) {
                continue;
            }
            OpConsultation c = oc.getOpConsultation();
            Patient p = c != null ? c.getPatient() : null;
            List<String> existingBills = oc.getOpid() != null
                ? saleRepository.findByOpidOrderByDesc(oc.getOpid()).stream()
                    .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
                    .map(PharmacySale::getBillNo)
                    .toList()
                : List.of();

            List<OpPharmacyPrescriptionResponse.Item> items = oc.getPrescriptions().stream()
                .map(rx -> {
                    MedicineMasterResponse matched = rx.getMedicineId() != null
                        ? medsById.get(rx.getMedicineId())
                        : null;
                    if (matched == null && rx.getDrugName() != null) {
                        matched = medsByName.get(rx.getDrugName().trim().toLowerCase(Locale.ROOT));
                    }
                    int avail = matched != null && matched.totalAvailableQty() != null ? matched.totalAvailableQty() : 0;
                    boolean inStock = matched != null && avail > 0;
                    int resolvedQty = (rx.getQuantity() != null && rx.getQuantity() > 0)
                        ? rx.getQuantity()
                        : computeRxQuantity(rx.getFrequency(), rx.getDurationDays());
                    return new OpPharmacyPrescriptionResponse.Item(
                        rx.getId(),
                        rx.getMedicineId(),
                        rx.getDrugName(),
                        rx.getDose(),
                        rx.getRoute(),
                        rx.getFrequency(),
                        rx.getDurationDays(),
                        resolvedQty,
                        rx.getInstructions(),
                        inStock,
                        matched != null ? matched.id() : null,
                        matched != null ? matched.itemCode() : null,
                        matched != null ? matched.name() : null,
                        avail,
                        matched != null ? matched.defaultSaleRate() : BigDecimal.ZERO,
                        matched != null ? matched.unitName() : null
                    );
                })
                .toList();

            result.add(new OpPharmacyPrescriptionResponse(
                oc.getId(),
                oc.getOpid(),
                p != null ? p.getPmrn() : normPmrn,
                formatPatientName(p),
                c != null ? c.getDoctor() : null,
                c != null ? c.getSpecialization() : null,
                c != null ? c.getRegistrationDate() : null,
                oc.getConsultationStatus(),
                oc.getProvisionalDiagnosis(),
                oc.getUpdatedAt(),
                existingBills,
                items
            ));
        }
        return result;
    }

    private PharmacyPaymentResponse toPaymentResponse(PharmacyPayment p) {
        return new PharmacyPaymentResponse(
            p.getId(),
            p.getReceiptNo(),
            p.getSale().getId(),
            p.getSale().getBillNo(),
            p.getIpid(),
            scale2(p.getAmount()),
            p.getPaymentMode(),
            p.getRemarks(),
            p.getPaidAt(),
            p.getCreatedBy()
        );
    }

    private int computeRxQuantity(String frequency, Integer durationDays) {
        int days = (durationDays != null && durationDays > 0) ? durationDays : 1;
        String f = frequency == null ? "BD" : frequency.trim().toUpperCase(Locale.ROOT);
        return switch (f) {
            case "OD", "HS", "PRN", "SOS" -> days;
            case "BD" -> 2 * days;
            case "TDS", "TID" -> 3 * days;
            case "QID" -> 4 * days;
            case "STAT" -> 1;
            default -> 2 * days;
        };
    }

    private BigDecimal roundRupee(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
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

    private record IpFinancialSnapshot(
        int activeBillsCount,
        BigDecimal grossTotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal netTotal,
        BigDecimal totalAdvanceCollected,
        BigDecimal totalAdvanceRefunded,
        BigDecimal totalAdvanceAdjusted,
        BigDecimal availableAdvanceBalance,
        BigDecimal totalDirectPaid,
        BigDecimal totalDueBalance,
        List<PharmacySaleResponse> bills,
        List<PharmacyIpAdvanceResponse> advances,
        List<PharmacyPaymentResponse> payments
    ) {}
}
