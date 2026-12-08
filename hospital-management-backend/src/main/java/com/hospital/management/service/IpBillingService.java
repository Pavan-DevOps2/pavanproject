package com.hospital.management.service;

import com.hospital.management.dto.IpAdvanceRequest;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpFinalizeBillRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAdvanceRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.ServiceMasterRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

@Service
public class IpBillingService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> VALID_ENTRY_TYPES = Set.of("ADVANCE", "SETTLEMENT", "REFUND");

    private final IpAdmissionRepository admissionRepository;
    private final IpChargeRepository chargeRepository;
    private final IpAdvanceRepository advanceRepository;
    private final IpFinalBillRepository finalBillRepository;
    private final ServiceMasterRepository serviceRepository;
    private ObjectProvider<LabOrderService> labOrderServiceProvider;
    private ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider;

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

        if ("CANCELLED".equals(admission.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot post charges to a cancelled admission");
        }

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

        boolean createdFromLabOrder = savedCharge.getDescription() != null
            && savedCharge.getDescription().contains("(IPL-");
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

        boolean createdFromWardSrv = savedCharge.getDescription() != null
            && (savedCharge.getDescription().contains("(SRV-") || savedCharge.getDescription().contains("(RAD-"));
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
        String entryType = request.entryType() != null && !request.entryType().isBlank()
            ? request.entryType().trim().toUpperCase()
            : "ADVANCE";
        if (!VALID_ENTRY_TYPES.contains(entryType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid entryType: " + entryType);
        }

        IpAdvance adv = new IpAdvance();
        adv.setReceiptNo(nextReceiptNo(LocalDate.now()));
        adv.setIpAdmission(admission);
        adv.setIpid(admission.getIpid());
        adv.setPatient(admission.getPatient());
        adv.setAmount(request.amount());
        adv.setPaymentMode(request.paymentMode().trim().toUpperCase());
        adv.setEntryType(entryType);
        adv.setReferenceNo(trimToNull(request.referenceNo()));
        adv.setRemarks(trimToNull(request.remarks()));
        adv.setReceivedAt(LocalDateTime.now());
        advanceRepository.save(adv);

        return buildLedger(admission);
    }

    @Transactional
    public IpBillingLedgerResponse finalizeBill(IpFinalizeBillRequest request) {
        IpAdmission admission = admissionRepository.findById(request.ipAdmissionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
        List<IpCharge> unbilledCharges = chargeRepository.findActiveUnbilledByAdmissionId(admission.getId());
        if (unbilledCharges.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No unbilled active charges to finalize");
        }

        BigDecimal gross = unbilledCharges.stream()
            .map(IpCharge::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = request.discountAmount() != null ? request.discountAmount() : BigDecimal.ZERO;
        BigDecimal charity = request.charityAmount() != null ? request.charityAmount() : BigDecimal.ZERO;
        BigDecimal net = gross.subtract(discount).subtract(charity).max(BigDecimal.ZERO);

        List<IpAdvance> advances = advanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(admission.getId());
        List<IpFinalBill> priorBills = finalBillRepository.findByIpAdmissionIdOrderByIdDesc(admission.getId());

        BigDecimal totalAdv = advances.stream()
            .filter(a -> !a.isCancelled() && ("ADVANCE".equals(a.getEntryType()) || "SETTLEMENT".equals(a.getEntryType())))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRefund = advances.stream()
            .filter(a -> !a.isCancelled() && "REFUND".equals(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal alreadyAdjusted = priorBills.stream()
            .filter(b -> !"CANCELLED".equals(b.getStatus()))
            .map(IpFinalBill::getAdvanceAdjusted)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal availableAdvance = totalAdv.subtract(totalRefund).subtract(alreadyAdjusted).max(BigDecimal.ZERO);
        BigDecimal advanceAdjusted = availableAdvance.min(net);
        BigDecimal remainingAfterAdvance = net.subtract(advanceAdjusted);
        BigDecimal balancePaid = request.balancePaid() != null ? request.balancePaid() : BigDecimal.ZERO;
        if (balancePaid.compareTo(remainingAfterAdvance) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Settlement payment exceeds remaining balance");
        }
        BigDecimal dueAmount = remainingAfterAdvance.subtract(balancePaid);
        BigDecimal refundAmount = availableAdvance.compareTo(net) > 0 ? availableAdvance.subtract(net) : BigDecimal.ZERO;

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
        bill.setAdvanceAdjusted(advanceAdjusted);
        bill.setBalancePaid(balancePaid);
        bill.setRefundAmount(refundAmount);
        bill.setDueAmount(dueAmount);
        bill.setStatus("FINALIZED");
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
            settlement.setAmount(balancePaid);
            settlement.setPaymentMode(
                request.paymentMode() != null && !request.paymentMode().isBlank()
                    ? request.paymentMode().trim().toUpperCase()
                    : "CASH"
            );
            settlement.setEntryType("SETTLEMENT");
            settlement.setReferenceNo(trimToNull(request.referenceNo()));
            settlement.setRemarks("Final settlement against " + savedBill.getBillNo());
            settlement.setReceivedAt(LocalDateTime.now());
            advanceRepository.save(settlement);
        }

        return buildLedger(admission);
    }

    private IpBillingLedgerResponse buildLedger(IpAdmission adm) {
        return IpBillingLedgerResponse.build(
            adm,
            chargeRepository.findByAdmissionIdOrdered(adm.getId()),
            advanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(adm.getId()),
            finalBillRepository.findByIpAdmissionIdOrderByIdDesc(adm.getId())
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

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
