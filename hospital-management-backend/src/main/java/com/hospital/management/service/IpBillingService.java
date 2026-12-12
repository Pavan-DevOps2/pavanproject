package com.hospital.management.service;

import com.hospital.management.dto.IpAdvanceRequest;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpFinalBillPaymentRequest;
import com.hospital.management.dto.IpFinalizeBillRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.PendingDiagnosticBillingItem;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.entity.RadiologyOrderItem;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAdvanceRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

@Service
public class IpBillingService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> VALID_ADVANCE_ENTRY_TYPES = Set.of("ADVANCE", "REFUND");

    private final IpAdmissionRepository admissionRepository;
    private final IpChargeRepository chargeRepository;
    private final IpAdvanceRepository advanceRepository;
    private final IpFinalBillRepository finalBillRepository;
    private final ServiceMasterRepository serviceRepository;
    private ObjectProvider<LabOrderService> labOrderServiceProvider;
    private ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider;
    private LabOrderRepository labOrderRepository;
    private LabOrderTestRepository labOrderTestRepository;
    private RadiologyOrderRepository radiologyOrderRepository;
    private RadiologyOrderItemRepository radiologyOrderItemRepository;
    private IpDischargeSummaryRepository dischargeSummaryRepository;
    private IpDischargeSummaryService dischargeSummaryService;

    public IpBillingService(
        IpAdmissionRepository admissionRepository,
        IpChargeRepository chargeRepository,
        IpAdvanceRepository advanceRepository,
        IpFinalBillRepository finalBillRepository,
        ServiceMasterRepository serviceRepository
    ) {
        this.admissionRepository = admissionRepository;
        this.chargeRepository = chargeRepository;
        this.advanceRepository = advanceRepository;
        this.finalBillRepository = finalBillRepository;
        this.serviceRepository = serviceRepository;
    }

    @Autowired(required = false)
    public void setLabOrderServiceProvider(ObjectProvider<LabOrderService> labOrderServiceProvider) {
        this.labOrderServiceProvider = labOrderServiceProvider;
    }

    @Autowired(required = false)
    public void setRadiologyOrderServiceProvider(ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider) {
        this.radiologyOrderServiceProvider = radiologyOrderServiceProvider;
    }

    @Autowired(required = false)
    public void setLabOrderRepository(LabOrderRepository labOrderRepository) {
        this.labOrderRepository = labOrderRepository;
    }

    @Autowired(required = false)
    public void setLabOrderTestRepository(LabOrderTestRepository labOrderTestRepository) {
        this.labOrderTestRepository = labOrderTestRepository;
    }

    @Autowired(required = false)
    public void setRadiologyOrderRepository(RadiologyOrderRepository radiologyOrderRepository) {
        this.radiologyOrderRepository = radiologyOrderRepository;
    }

    @Autowired(required = false)
    public void setRadiologyOrderItemRepository(RadiologyOrderItemRepository radiologyOrderItemRepository) {
        this.radiologyOrderItemRepository = radiologyOrderItemRepository;
    }

    @Autowired(required = false)
    public void setDischargeSummaryRepository(IpDischargeSummaryRepository dischargeSummaryRepository) {
        this.dischargeSummaryRepository = dischargeSummaryRepository;
    }

    @Autowired(required = false)
    public void setDischargeSummaryService(IpDischargeSummaryService dischargeSummaryService) {
        this.dischargeSummaryService = dischargeSummaryService;
    }

    @Transactional(readOnly = true)
    public List<PendingDiagnosticBillingItem> getPendingDoctorOrders(Long admissionId) {
        IpAdmission adm = admissionRepository.findById(admissionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + admissionId));
        List<PendingDiagnosticBillingItem> out = new java.util.ArrayList<>();
        Patient p = adm.getPatient();
        String pName = p != null ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim() : "";

        if (labOrderRepository != null && labOrderTestRepository != null) {
            for (LabOrder lo : labOrderRepository.findUnbilledOrders("IP", null, adm.getIpid(), null)) {
                for (LabOrderTest ot : labOrderTestRepository.findByLabOrderIdOrdered(lo.getId())) {
                    ServiceMaster svc = serviceRepository.findByLabTestId(ot.getLabTest().getId()).orElse(null);
                    BigDecimal rate = svc != null
                        ? resolveIpTierRate(svc, adm.getWardName(), adm.getBedType())
                        : (ot.getLabTest().getTestPrice() != null ? ot.getLabTest().getTestPrice() : BigDecimal.ZERO);
                    out.add(new PendingDiagnosticBillingItem(
                        "LAB",
                        lo.getId(),
                        lo.getLabOrderNo(),
                        "IP",
                        adm.getOpid(),
                        adm.getIpid(),
                        p != null ? p.getId() : null,
                        pName,
                        adm.getPmrn(),
                        lo.getOrderingDoctor(),
                        lo.getOrderDateTime(),
                        lo.getPriority(),
                        svc != null ? svc.getId() : null,
                        svc != null ? svc.getCode() : ot.getTestCodeSnapshot(),
                        svc != null ? svc.getName() : ot.getTestNameSnapshot(),
                        svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Laboratory",
                        ot.getLabTest().getId(),
                        null,
                        rate != null ? rate : BigDecimal.ZERO
                    ));
                }
            }
        }

        if (radiologyOrderRepository != null && radiologyOrderItemRepository != null) {
            List<RadiologyOrder> radOrders = radiologyOrderRepository.findUnbilledOrders("IP", null, adm.getIpid(), null);
            if (!radOrders.isEmpty()) {
                var byOrder = radiologyOrderItemRepository.findByOrderIds(radOrders.stream().map(RadiologyOrder::getId).toList())
                    .stream().collect(java.util.stream.Collectors.groupingBy(it -> it.getRadOrder().getId()));
                for (RadiologyOrder ro : radOrders) {
                    for (RadiologyOrderItem item : byOrder.getOrDefault(ro.getId(), List.of())) {
                        if ("CANCELLED".equalsIgnoreCase(item.getItemStatus())) continue;
                        RadiologyStudy study = item.getStudy();
                        ServiceMaster svc = serviceRepository.findByRadiologyStudyId(study.getId()).orElse(null);
                        BigDecimal rate = svc != null
                            ? resolveIpTierRate(svc, adm.getWardName(), adm.getBedType())
                            : resolveRadStudyIpRate(study, adm.getWardName(), adm.getBedType());
                        out.add(new PendingDiagnosticBillingItem(
                            "RADIOLOGY",
                            ro.getId(),
                            ro.getRadOrderNo(),
                            "IP",
                            adm.getOpid(),
                            adm.getIpid(),
                            p != null ? p.getId() : null,
                            pName,
                            adm.getPmrn(),
                            ro.getOrderingDoctor(),
                            ro.getOrderDateTime(),
                            ro.getPriority(),
                            svc != null ? svc.getId() : null,
                            svc != null ? svc.getCode() : item.getStudyCode(),
                            svc != null ? svc.getName() : item.getStudyName(),
                            svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Radiology",
                            null,
                            study.getId(),
                            rate != null ? rate : BigDecimal.ZERO
                        ));
                    }
                }
            }
        }
        return out;
    }

    private BigDecimal resolveRadStudyIpRate(RadiologyStudy study, String wardName, String bedType) {
        String combined = ((wardName != null ? wardName : "") + " " + (bedType != null ? bedType : "")).toUpperCase();
        if (combined.contains("ICU") || combined.contains("NICU")) return study.getIpIcuRate();
        if (combined.contains("SEMI") || combined.contains("SPECIAL") || combined.contains("PRIVATE")) return study.getIpSpecialRate();
        return study.getIpGeneralRate();
    }

    @Transactional(readOnly = true)
    public IpBillingLedgerResponse getLedger(Long admissionId) {
        IpAdmission admission = admissionRepository.findById(admissionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + admissionId));
        return buildLedger(admission);
    }

    @Transactional(readOnly = true)
    public IpBillingLedgerResponse getLedgerByIpid(String ipid) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IPID not found: " + ipid));
        return buildLedger(admission);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<IpBillingLedgerResponse.IpFinalBillDto> listFinalBills(
        String search,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<IpFinalBill> result = finalBillRepository.search(trimToNull(search), pageable);
        return LabPageResponse.from(result, IpBillingLedgerResponse.IpFinalBillDto::from);
    }

    @Transactional
    public IpBillingLedgerResponse postCharge(IpChargeRequest request) {
        IpAdmission admission = admissionRepository.findById(request.ipAdmissionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));

        if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot post charges to a cancelled admission");
        }
        if ("DISCHARGED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot post charges to a discharged admission");
        }
        ensureBillingOpen(admission);

        ServiceMaster service = null;
        if (request.serviceId() != null) {
            service = serviceRepository.findDetailedById(request.serviceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        }

        BigDecimal gross = request.unitPrice().multiply(BigDecimal.valueOf(request.quantity()));
        BigDecimal discount = request.discountAmount() != null ? request.discountAmount() : BigDecimal.ZERO;
        BigDecimal net = gross.subtract(discount).max(BigDecimal.ZERO);

        IpCharge charge = new IpCharge();
        charge.setIpAdmission(admission);
        charge.setIpid(admission.getIpid());
        charge.setPatient(admission.getPatient());
        charge.setChargeDate(LocalDateTime.now());
        charge.setService(service);
        charge.setItemCode(request.itemCode() != null ? request.itemCode() : (service != null ? service.getCode() : null));
        charge.setDescription(request.description().trim());
        charge.setCategoryName(
            request.categoryName() != null
                ? request.categoryName()
                : (service != null ? service.getCategory().getName() : "General")
        );
        charge.setWardName(admission.getWardName());
        charge.setBedNumber(admission.getBedNumber());
        charge.setQuantity(request.quantity());
        charge.setUnitPrice(request.unitPrice());
        charge.setDiscountAmount(discount);
        charge.setNetAmount(net);
        charge.setSourceType(request.sourceType() != null ? request.sourceType().trim().toUpperCase() : "MANUAL");
        Long resolvedLabTestId = request.labTestId() != null
            ? request.labTestId()
            : (service != null && service.getLabTest() != null ? service.getLabTest().getId() : null);
        charge.setLabTestId(resolvedLabTestId);
        IpCharge savedCharge = chargeRepository.save(charge);

        if (request.labOrderId() != null && labOrderRepository != null) {
            labOrderRepository.findById(request.labOrderId()).ifPresent(lo -> {
                lo.setBillingStatus("BILLED");
                lo.setBillRefNo("CHG-" + savedCharge.getId());
                labOrderRepository.save(lo);
            });
        }
        if (request.radiologyOrderId() != null && radiologyOrderRepository != null) {
            radiologyOrderRepository.findById(request.radiologyOrderId()).ifPresent(ro -> {
                ro.setBillingStatus("BILLED");
                ro.setBillRefNo("CHG-" + savedCharge.getId());
                radiologyOrderRepository.save(ro);
            });
        }

        boolean createdFromLabOrder = request.labOrderId() != null || (savedCharge.getDescription() != null
            && savedCharge.getDescription().contains("(IPL-"));
        if (resolvedLabTestId != null && !createdFromLabOrder && labOrderServiceProvider != null) {
            LabOrderService labOrderService = labOrderServiceProvider.getIfAvailable();
            if (labOrderService != null) {
                labOrderService.createOrder(new LabOrderCreateRequest(
                    "IP",
                    admission.getPatient().getId(),
                    admission.getOpid(),
                    admission.getId(),
                    admission.getIpid(),
                    admission.getDoctor(),
                    request.priority() != null ? request.priority() : "ROUTINE",
                    "BILLED",
                    "CHG-" + savedCharge.getId(),
                    false,
                    "Auto-created from IP Billing charge #" + savedCharge.getId(),
                    List.of(resolvedLabTestId)
                ));
            }
        }

        boolean createdFromWardSrv = request.radiologyOrderId() != null || (savedCharge.getDescription() != null
            && (savedCharge.getDescription().contains("(SRV-") || savedCharge.getDescription().contains("(RAD-")));
        if (service != null && service.getRadiologyStudy() != null && !createdFromWardSrv && radiologyOrderServiceProvider != null) {
            RadiologyOrderService radOrderService = radiologyOrderServiceProvider.getIfAvailable();
            if (radOrderService != null) {
                radOrderService.createOrder(new RadiologyDtos.OrderCreateRequest(
                    "IP",
                    admission.getPatient().getId(),
                    admission.getOpid(),
                    admission.getId(),
                    admission.getIpid(),
                    admission.getDoctor(),
                    request.priority() != null ? request.priority() : "ROUTINE",
                    "BILLED",
                    "CHG-" + savedCharge.getId(),
                    savedCharge.getDescription(),
                    "Auto-created from IP Billing charge #" + savedCharge.getId(),
                    List.of(service.getRadiologyStudy().getId())
                ));
            }
        }

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse postDailyBedRent(Long admissionId) {
        IpAdmission admission = admissionRepository.findById(admissionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
        if (!"ADMITTED".equals(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bed rent can only be posted for ADMITTED patients");
        }

        String tierCode = resolveBedServiceCode(admission.getWardName(), admission.getBedType());
        ServiceMaster bedService = serviceRepository.findByCodeIgnoreCase(tierCode)
            .orElseGet(() -> serviceRepository.findByCodeIgnoreCase("BED-GEN").orElse(null));

        BigDecimal rate = bedService != null ? resolveIpTierRate(bedService, admission.getWardName(), admission.getBedType()) : new BigDecimal("800.00");
        String desc = "Daily Bed Rent - " + (admission.getWardName() != null ? admission.getWardName() : "Ward")
            + (admission.getBedNumber() != null ? " / Bed " + admission.getBedNumber() : "");

        return postCharge(new IpChargeRequest(
            admissionId,
            bedService != null ? bedService.getId() : null,
            desc,
            bedService != null ? bedService.getCode() : "BED-RENT",
            "Ward & Bed Charges",
            1,
            rate,
            BigDecimal.ZERO,
            "BED_RENT",
            null,
            null
        ));
    }

    @Transactional
    public IpBillingLedgerResponse cancelCharge(Long chargeId) {
        IpCharge charge = chargeRepository.findById(chargeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP charge not found"));
        ensureBillingOpen(charge.getIpAdmission());
        if (charge.getFinalBillId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel a charge already finalized into an IP bill");
        }
        charge.setCancelled(true);
        chargeRepository.save(charge);
        return buildLedger(charge.getIpAdmission());
    }

    @Transactional
    public IpBillingLedgerResponse recordAdvance(IpAdvanceRequest request) {
        IpAdmission admission = admissionRepository.findById(request.ipAdmissionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
        if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot record advance or refund for a cancelled admission");
        }
        ensureBillingOpen(admission);

        String entryType = request.entryType() != null && !request.entryType().isBlank()
            ? request.entryType().trim().toUpperCase()
            : "ADVANCE";
        if (!VALID_ADVANCE_ENTRY_TYPES.contains(entryType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid entryType: " + entryType + " (use ADVANCE or REFUND)"
            );
        }
        if ("ADVANCE".equals(entryType) && "DISCHARGED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cannot collect new IP advance after discharge; settle pending dues against a Final Bill."
            );
        }
        BigDecimal advAmount = roundRupee(request.amount());
        if ("REFUND".equals(entryType)) {
            BigDecimal availableAdvance = roundRupee(computeAvailableAdvance(admission.getId()));
            if (advAmount.compareTo(availableAdvance) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Refund amount exceeds available unadjusted advance (₹" + availableAdvance + ")"
                );
            }
        }

        IpAdvance adv = new IpAdvance();
        adv.setReceiptNo(nextReceiptNo(LocalDate.now()));
        adv.setIpAdmission(admission);
        adv.setIpid(admission.getIpid());
        adv.setPatient(admission.getPatient());
        adv.setAmount(advAmount);
        adv.setPaymentMode(request.paymentMode().trim().toUpperCase());
        adv.setEntryType(entryType);
        adv.setReferenceNo(trimToNull(request.referenceNo()));
        adv.setRemarks(trimToNull(request.remarks()));
        adv.setReceivedAt(LocalDateTime.now());
        advanceRepository.save(adv);

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse cancelAdvance(Long advanceId) {
        IpAdvance adv = advanceRepository.findById(advanceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP advance entry not found"));
        if (adv.isCancelled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Advance entry is already cancelled");
        }
        ensureBillingOpen(adv.getIpAdmission());

        if ("SETTLEMENT".equalsIgnoreCase(adv.getEntryType())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Settlement payments linked to a Final Bill cannot be cancelled directly"
            );
        }
        if ("ADVANCE".equalsIgnoreCase(adv.getEntryType())) {
            BigDecimal availableAdvance = computeAvailableAdvance(adv.getIpAdmission().getId());
            if (availableAdvance.compareTo(adv.getAmount()) < 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot cancel an advance that has already been adjusted against a Final Bill or refunded"
                );
            }
        }

        adv.setCancelled(true);
        advanceRepository.save(adv);
        return buildLedger(adv.getIpAdmission());
    }

    @Transactional
    public IpBillingLedgerResponse finalizeBill(IpFinalizeBillRequest request) {
        IpAdmission admission = admissionRepository.findById(request.ipAdmissionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
        if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot finalize bill for a cancelled admission");
        }
        ensureBillingOpen(admission);

        List<IpCharge> unbilledCharges = chargeRepository.findActiveUnbilledByAdmissionId(admission.getId());
        if (unbilledCharges.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No unbilled active charges to finalize");
        }

        BigDecimal gross = roundRupee(unbilledCharges.stream()
            .map(IpCharge::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add));

        BigDecimal discount = roundRupee(request.discountAmount());
        BigDecimal charity = roundRupee(request.charityAmount());
        BigDecimal net = roundRupee(gross.subtract(discount).subtract(charity).max(BigDecimal.ZERO));

        BigDecimal requestedSponsor = roundRupee(request.sponsorAmount());
        if (requestedSponsor.compareTo(net) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Insurance/Sponsor amount cannot exceed net bill amount (₹" + net + ")"
            );
        }
        BigDecimal patientPayable = roundRupee(net.subtract(requestedSponsor).max(BigDecimal.ZERO));

        BigDecimal availableAdvance = roundRupee(computeAvailableAdvance(admission.getId()));
        BigDecimal advanceAdjusted = availableAdvance.min(patientPayable);
        BigDecimal remainingAfterAdvance = roundRupee(patientPayable.subtract(advanceAdjusted).max(BigDecimal.ZERO));
        BigDecimal balancePaid = roundRupee(request.balancePaid());
        if (balancePaid.compareTo(remainingAfterAdvance) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Settlement payment exceeds remaining balance");
        }
        BigDecimal dueAmount = roundRupee(remainingAfterAdvance.subtract(balancePaid).max(BigDecimal.ZERO));
        BigDecimal refundAmount = availableAdvance.compareTo(patientPayable) > 0
            ? roundRupee(availableAdvance.subtract(patientPayable))
            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        String resolvedMode = request.paymentMode() != null && !request.paymentMode().isBlank()
            ? request.paymentMode().trim().toUpperCase()
            : "CASH";

        LocalDate today = LocalDate.now();
        IpFinalBill bill = new IpFinalBill();
        bill.setBillNo(nextBillNo(today));
        bill.setIpAdmission(admission);
        bill.setIpid(admission.getIpid());
        bill.setPatient(admission.getPatient());
        bill.setBillDate(today);
        bill.setGrossAmount(gross);
        bill.setDiscountAmount(discount);
        bill.setCharityAmount(charity);
        bill.setNetAmount(net);
        bill.setSponsorAmount(requestedSponsor);
        bill.setAdvanceAdjusted(advanceAdjusted);
        bill.setBalancePaid(balancePaid);
        bill.setRefundAmount(refundAmount);
        bill.setDueAmount(dueAmount);
        bill.setFeeType(trimToNull(admission.getFeeType()));
        bill.setStatus(resolveFinalBillStatus(dueAmount, requestedSponsor.add(advanceAdjusted).add(balancePaid)));
        bill.setPaymentMode(
            balancePaid.compareTo(BigDecimal.ZERO) > 0
                ? resolvedMode
                : (advanceAdjusted.compareTo(BigDecimal.ZERO) > 0
                    ? "ADVANCE"
                    : (requestedSponsor.compareTo(BigDecimal.ZERO) > 0 ? "INSURANCE" : null))
        );
        bill.setRemarks(trimToNull(request.remarks()));

        IpFinalBill savedBill = finalBillRepository.save(bill);
        for (IpCharge c : unbilledCharges) {
            c.setFinalBillId(savedBill.getId());
        }
        chargeRepository.saveAll(unbilledCharges);

        if (balancePaid.compareTo(BigDecimal.ZERO) > 0) {
            IpAdvance settlement = new IpAdvance();
            settlement.setReceiptNo(nextReceiptNo(today));
            settlement.setIpAdmission(admission);
            settlement.setIpid(admission.getIpid());
            settlement.setPatient(admission.getPatient());
            settlement.setFinalBillId(savedBill.getId());
            settlement.setAmount(balancePaid);
            settlement.setPaymentMode(resolvedMode);
            settlement.setEntryType("SETTLEMENT");
            settlement.setReferenceNo(trimToNull(request.referenceNo()));
            settlement.setRemarks("Final settlement against " + savedBill.getBillNo());
            settlement.setReceivedAt(LocalDateTime.now());
            advanceRepository.save(settlement);
        }

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse collectFinalBillPayment(Long finalBillId, IpFinalBillPaymentRequest request) {
        IpFinalBill bill = finalBillRepository.findDetailedById(finalBillId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP final bill not found"));
        if ("CANCELLED".equalsIgnoreCase(bill.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot collect payment on a cancelled IP final bill");
        }
        IpAdmission admission = bill.getIpAdmission();
        ensureBillingOpen(admission);

        BigDecimal currentDue = roundRupee(bill.getDueAmount());
        if (currentDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Final bill is already fully settled");
        }
        BigDecimal payAmount = roundRupee(request.amount());
        if (payAmount.compareTo(currentDue) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Payment amount exceeds remaining due (₹" + currentDue + ")"
            );
        }

        String mode = request.paymentMode().trim().toUpperCase();
        BigDecimal newBalancePaid = roundRupee((bill.getBalancePaid() != null ? bill.getBalancePaid() : BigDecimal.ZERO)
            .add(payAmount));
        BigDecimal newDue = roundRupee(currentDue.subtract(payAmount).max(BigDecimal.ZERO));
        BigDecimal totalCovered = (bill.getSponsorAmount() != null ? bill.getSponsorAmount() : BigDecimal.ZERO)
            .add(bill.getAdvanceAdjusted() != null ? bill.getAdvanceAdjusted() : BigDecimal.ZERO)
            .add(newBalancePaid);

        bill.setBalancePaid(newBalancePaid);
        bill.setDueAmount(newDue);
        bill.setPaymentMode(mode);
        bill.setStatus(resolveFinalBillStatus(newDue, totalCovered));
        finalBillRepository.save(bill);

        IpAdvance settlement = new IpAdvance();
        settlement.setReceiptNo(nextReceiptNo(LocalDate.now()));
        settlement.setIpAdmission(admission);
        settlement.setIpid(admission.getIpid());
        settlement.setPatient(admission.getPatient());
        settlement.setFinalBillId(bill.getId());
        settlement.setAmount(payAmount);
        settlement.setPaymentMode(mode);
        settlement.setEntryType("SETTLEMENT");
        settlement.setReferenceNo(trimToNull(request.referenceNo()));
        String extra = trimToNull(request.remarks());
        settlement.setRemarks(
            "Due settlement against " + bill.getBillNo() + (extra != null ? " — " + extra : "")
        );
        settlement.setReceivedAt(LocalDateTime.now());
        advanceRepository.save(settlement);

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse cancelFinalBill(Long finalBillId) {
        IpFinalBill bill = finalBillRepository.findDetailedById(finalBillId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP final bill not found"));
        if ("CANCELLED".equalsIgnoreCase(bill.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Final bill is already cancelled");
        }
        IpAdmission admission = bill.getIpAdmission();
        ensureBillingOpen(admission);

        List<IpCharge> billCharges = chargeRepository.findByFinalBillIdOrdered(bill.getId());
        for (IpCharge chg : billCharges) {
            chg.setFinalBillId(null);
        }
        if (!billCharges.isEmpty()) {
            chargeRepository.saveAll(billCharges);
        }

        List<IpAdvance> linkedSettlements = advanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(admission.getId())
            .stream()
            .filter(a -> !a.isCancelled() && "SETTLEMENT".equalsIgnoreCase(a.getEntryType()))
            .filter(a -> java.util.Objects.equals(a.getFinalBillId(), bill.getId())
                || (a.getFinalBillId() == null && a.getRemarks() != null && a.getRemarks().contains(bill.getBillNo())))
            .toList();
        for (IpAdvance s : linkedSettlements) {
            s.setCancelled(true);
        }
        if (!linkedSettlements.isEmpty()) {
            advanceRepository.saveAll(linkedSettlements);
        }

        bill.setStatus("CANCELLED");
        finalBillRepository.save(bill);

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse setDischargeBillingCleared(Long admissionId, boolean cleared) {
        IpAdmission admission = admissionRepository.findById(admissionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));

        if (cleared) {
            List<IpCharge> unbilled = chargeRepository.findActiveUnbilledByAdmissionId(admission.getId());
            if (!unbilled.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Finalize active unbilled charges before closing IP Billing."
                );
            }
            IpBillingLedgerResponse snapshot = buildLedger(admission);
            if (snapshot.totalFinalBillDue().compareTo(BigDecimal.ZERO) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Final bill due ₹" + snapshot.totalFinalBillDue() + " must be settled before closing IP Billing."
                );
            }
            if (snapshot.estimatedNetDue().compareTo(BigDecimal.ZERO) > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Remaining net due ₹" + snapshot.estimatedNetDue() + " must be settled before closing IP Billing."
                );
            }
        }

        if (dischargeSummaryService == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Discharge summary service unavailable");
        }
        dischargeSummaryService.syncBillingClearance(admission, cleared, SecurityUtils.currentUsernameOrSystem());
        return buildLedger(admission);
    }

    private BigDecimal computeAvailableAdvance(Long admissionId) {
        List<IpAdvance> advances = advanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(admissionId);
        List<IpFinalBill> priorBills = finalBillRepository.findByIpAdmissionIdOrderByIdDesc(admissionId);

        BigDecimal totalAdv = advances.stream()
            .filter(a -> !a.isCancelled() && "ADVANCE".equalsIgnoreCase(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRefund = advances.stream()
            .filter(a -> !a.isCancelled() && "REFUND".equalsIgnoreCase(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal alreadyAdjusted = priorBills.stream()
            .filter(b -> !"CANCELLED".equalsIgnoreCase(b.getStatus()))
            .map(IpFinalBill::getAdvanceAdjusted)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return totalAdv.subtract(totalRefund).subtract(alreadyAdjusted).max(BigDecimal.ZERO);
    }

    private void ensureBillingOpen(IpAdmission admission) {
        if (dischargeSummaryRepository == null || admission == null || admission.getIpid() == null) {
            return;
        }
        dischargeSummaryRepository.findByIpidWithAdmission(admission.getIpid()).ifPresent(ds -> {
            if ("FINALIZED".equalsIgnoreCase(ds.getStatus())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Discharge Summary is FINALIZED and IP Billing is locked."
                );
            }
            if (ds.isBillingCleared()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "IP Billing is closed. Reopen IP Billing before modifying charges, advances, or bills."
                );
            }
        });
    }

    private String resolveFinalBillStatus(BigDecimal dueAmount, BigDecimal totalCoveredAmount) {
        if (dueAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return "SETTLED";
        }
        if (totalCoveredAmount.compareTo(BigDecimal.ZERO) > 0) {
            return "PARTIAL";
        }
        return "DUE";
    }

    private IpBillingLedgerResponse buildLedger(IpAdmission adm) {
        IpDischargeSummary summary = dischargeSummaryRepository != null
            ? dischargeSummaryRepository.findByIpidWithAdmission(adm.getIpid()).orElse(null)
            : null;
        return IpBillingLedgerResponse.build(
            adm,
            chargeRepository.findByAdmissionIdOrdered(adm.getId()),
            advanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(adm.getId()),
            finalBillRepository.findByIpAdmissionIdOrderByIdDesc(adm.getId()),
            summary
        );
    }

    private String resolveBedServiceCode(String wardName, String bedType) {
        String combined = ((wardName != null ? wardName : "") + " " + (bedType != null ? bedType : "")).toUpperCase();
        if (combined.contains("ICU") || combined.contains("NICU")) return "BED-ICU";
        if (combined.contains("PRIVATE") || combined.contains("PVT")) return "BED-PVT";
        if (combined.contains("SEMI") || combined.contains("SPECIAL")) return "BED-SEMI";
        return "BED-GEN";
    }

    private BigDecimal resolveIpTierRate(ServiceMaster svc, String wardName, String bedType) {
        String combined = ((wardName != null ? wardName : "") + " " + (bedType != null ? bedType : "")).toUpperCase();
        if (combined.contains("ICU") || combined.contains("NICU")) return svc.getIpIcuRate();
        if (combined.contains("SEMI") || combined.contains("SPECIAL") || combined.contains("PRIVATE")) {
            return svc.getIpSpecialRate();
        }
        return svc.getIpGeneralRate();
    }

    private String nextReceiptNo(LocalDate date) {
        String prefix = "IPA-" + date.format(DATE_FMT);
        int nextSeq = advanceRepository.findMaxReceiptNoByPrefix(prefix)
            .map(max -> Integer.parseInt(max.substring(prefix.length())) + 1)
            .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }

    private String nextBillNo(LocalDate date) {
        String prefix = "IPB-" + date.format(DATE_FMT);
        int nextSeq = finalBillRepository.findMaxBillNoByPrefix(prefix)
            .map(max -> Integer.parseInt(max.substring(prefix.length())) + 1)
            .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }

    private BigDecimal roundRupee(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
