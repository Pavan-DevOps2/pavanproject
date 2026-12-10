package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.Patient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record IpBillingLedgerResponse(
    Long ipAdmissionId,
    String ipid,
    String pmrn,
    String opid,
    String patientName,
    Integer age,
    String ageUnit,
    String gender,
    String mobileNumber,
    String status,
    String wardName,
    String bedNumber,
    String bedType,
    String specialization,
    String doctor,
    LocalDateTime admitDateTime,
    BigDecimal unbilledGross,
    BigDecimal billedGross,
    BigDecimal totalGrossCharges,
    BigDecimal totalAdvancesReceived,
    BigDecimal totalRefunded,
    BigDecimal netAdvances,
    BigDecimal estimatedNetDue,
    BigDecimal estimatedRefundable,
    List<IpChargeDto> charges,
    List<IpAdvanceDto> advances,
    List<IpFinalBillDto> finalBills,
    boolean billingCleared,
    String dischargeSummaryCode,
    String dischargeSummaryStatus,
    String feeType,
    BigDecimal totalBillDiscounts,
    BigDecimal totalBillSponsor,
    BigDecimal totalNetCharges,
    BigDecimal totalSettlementsPaid,
    BigDecimal availableAdvance,
    BigDecimal totalFinalBillDue
) {
    public IpBillingLedgerResponse(
        Long ipAdmissionId,
        String ipid,
        String pmrn,
        String opid,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String status,
        String wardName,
        String bedNumber,
        String bedType,
        String specialization,
        String doctor,
        LocalDateTime admitDateTime,
        BigDecimal unbilledGross,
        BigDecimal billedGross,
        BigDecimal totalGrossCharges,
        BigDecimal totalAdvancesReceived,
        BigDecimal totalRefunded,
        BigDecimal netAdvances,
        BigDecimal estimatedNetDue,
        BigDecimal estimatedRefundable,
        List<IpChargeDto> charges,
        List<IpAdvanceDto> advances,
        List<IpFinalBillDto> finalBills
    ) {
        this(
            ipAdmissionId, ipid, pmrn, opid, patientName, age, ageUnit, gender, mobileNumber, status,
            wardName, bedNumber, bedType, specialization, doctor, admitDateTime, unbilledGross, billedGross,
            totalGrossCharges, totalAdvancesReceived, totalRefunded, netAdvances, estimatedNetDue,
            estimatedRefundable, charges, advances, finalBills, false, null, null,
            null, BigDecimal.ZERO, BigDecimal.ZERO, totalGrossCharges, BigDecimal.ZERO, netAdvances, BigDecimal.ZERO
        );
    }

    public IpBillingLedgerResponse(
        Long ipAdmissionId,
        String ipid,
        String pmrn,
        String opid,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String status,
        String wardName,
        String bedNumber,
        String bedType,
        String specialization,
        String doctor,
        LocalDateTime admitDateTime,
        BigDecimal unbilledGross,
        BigDecimal billedGross,
        BigDecimal totalGrossCharges,
        BigDecimal totalAdvancesReceived,
        BigDecimal totalRefunded,
        BigDecimal netAdvances,
        BigDecimal estimatedNetDue,
        BigDecimal estimatedRefundable,
        List<IpChargeDto> charges,
        List<IpAdvanceDto> advances,
        List<IpFinalBillDto> finalBills,
        boolean billingCleared,
        String dischargeSummaryCode,
        String dischargeSummaryStatus
    ) {
        this(
            ipAdmissionId, ipid, pmrn, opid, patientName, age, ageUnit, gender, mobileNumber, status,
            wardName, bedNumber, bedType, specialization, doctor, admitDateTime, unbilledGross, billedGross,
            totalGrossCharges, totalAdvancesReceived, totalRefunded, netAdvances, estimatedNetDue,
            estimatedRefundable, charges, advances, finalBills, billingCleared, dischargeSummaryCode,
            dischargeSummaryStatus, null, BigDecimal.ZERO, BigDecimal.ZERO, totalGrossCharges,
            BigDecimal.ZERO, netAdvances, BigDecimal.ZERO
        );
    }

    public record IpChargeDto(
        Long id,
        LocalDateTime chargeDate,
        Long serviceId,
        String itemCode,
        String description,
        String categoryName,
        String wardName,
        String bedNumber,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal discountAmount,
        BigDecimal netAmount,
        String sourceType,
        Long labTestId,
        Long finalBillId,
        boolean cancelled,
        String finalBillNo
    ) {
        public IpChargeDto(
            Long id,
            LocalDateTime chargeDate,
            Long serviceId,
            String itemCode,
            String description,
            String categoryName,
            String wardName,
            String bedNumber,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal discountAmount,
            BigDecimal netAmount,
            String sourceType,
            Long labTestId,
            Long finalBillId,
            boolean cancelled
        ) {
            this(
                id, chargeDate, serviceId, itemCode, description, categoryName, wardName, bedNumber,
                quantity, unitPrice, discountAmount, netAmount, sourceType, labTestId, finalBillId,
                cancelled, null
            );
        }

        public static IpChargeDto from(IpCharge c) {
            return from(c, Map.of());
        }

        public static IpChargeDto from(IpCharge c, Map<Long, String> billNoById) {
            return new IpChargeDto(
                c.getId(),
                c.getChargeDate(),
                c.getService() != null ? c.getService().getId() : null,
                c.getItemCode(),
                c.getDescription(),
                c.getCategoryName(),
                c.getWardName(),
                c.getBedNumber(),
                c.getQuantity(),
                c.getUnitPrice(),
                c.getDiscountAmount(),
                c.getNetAmount(),
                c.getSourceType(),
                c.getLabTestId(),
                c.getFinalBillId(),
                c.isCancelled(),
                c.getFinalBillId() != null ? billNoById.get(c.getFinalBillId()) : null
            );
        }
    }

    public record IpAdvanceDto(
        Long id,
        String receiptNo,
        BigDecimal amount,
        String paymentMode,
        String entryType,
        String referenceNo,
        String remarks,
        LocalDateTime receivedAt,
        boolean cancelled,
        Long finalBillId
    ) {
        public IpAdvanceDto(
            Long id,
            String receiptNo,
            BigDecimal amount,
            String paymentMode,
            String entryType,
            String referenceNo,
            String remarks,
            LocalDateTime receivedAt,
            boolean cancelled
        ) {
            this(id, receiptNo, amount, paymentMode, entryType, referenceNo, remarks, receivedAt, cancelled, null);
        }

        public static IpAdvanceDto from(IpAdvance a) {
            return new IpAdvanceDto(
                a.getId(),
                a.getReceiptNo(),
                a.getAmount(),
                a.getPaymentMode(),
                a.getEntryType(),
                a.getReferenceNo(),
                a.getRemarks(),
                a.getReceivedAt(),
                a.isCancelled(),
                a.getFinalBillId()
            );
        }
    }

    public record IpFinalBillDto(
        Long id,
        String billNo,
        LocalDate billDate,
        BigDecimal grossAmount,
        BigDecimal discountAmount,
        BigDecimal charityAmount,
        BigDecimal netAmount,
        BigDecimal advanceAdjusted,
        BigDecimal balancePaid,
        BigDecimal refundAmount,
        BigDecimal dueAmount,
        String status,
        String remarks,
        LocalDateTime createdAt,
        String paymentMode,
        BigDecimal sponsorAmount,
        String feeType
    ) {
        public IpFinalBillDto(
            Long id,
            String billNo,
            LocalDate billDate,
            BigDecimal grossAmount,
            BigDecimal discountAmount,
            BigDecimal charityAmount,
            BigDecimal netAmount,
            BigDecimal advanceAdjusted,
            BigDecimal balancePaid,
            BigDecimal refundAmount,
            BigDecimal dueAmount,
            String status,
            String remarks,
            LocalDateTime createdAt
        ) {
            this(
                id, billNo, billDate, grossAmount, discountAmount, charityAmount, netAmount,
                advanceAdjusted, balancePaid, refundAmount, dueAmount, status, remarks, createdAt,
                null, BigDecimal.ZERO, null
            );
        }

        public static IpFinalBillDto from(IpFinalBill b) {
            return new IpFinalBillDto(
                b.getId(),
                b.getBillNo(),
                b.getBillDate(),
                b.getGrossAmount(),
                b.getDiscountAmount(),
                b.getCharityAmount(),
                b.getNetAmount(),
                b.getAdvanceAdjusted(),
                b.getBalancePaid(),
                b.getRefundAmount(),
                b.getDueAmount(),
                b.getStatus(),
                b.getRemarks(),
                b.getCreatedAt(),
                b.getPaymentMode(),
                b.getSponsorAmount() != null ? b.getSponsorAmount() : BigDecimal.ZERO,
                b.getFeeType()
            );
        }
    }

    public static String formatPatientName(Patient p) {
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    public static IpBillingLedgerResponse build(
        IpAdmission adm,
        List<IpCharge> charges,
        List<IpAdvance> advances,
        List<IpFinalBill> bills
    ) {
        return build(adm, charges, advances, bills, null);
    }

    public static IpBillingLedgerResponse build(
        IpAdmission adm,
        List<IpCharge> charges,
        List<IpAdvance> advances,
        List<IpFinalBill> bills,
        IpDischargeSummary summary
    ) {
        Patient p = adm.getPatient();
        Map<Long, String> billNoById = bills.stream()
            .filter(b -> b.getId() != null && b.getBillNo() != null)
            .collect(Collectors.toMap(IpFinalBill::getId, IpFinalBill::getBillNo, (a, b) -> a));

        BigDecimal unbilledGross = charges.stream()
            .filter(c -> !c.isCancelled() && c.getFinalBillId() == null)
            .map(IpCharge::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal billedGross = charges.stream()
            .filter(c -> !c.isCancelled() && c.getFinalBillId() != null)
            .map(IpCharge::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGross = unbilledGross.add(billedGross);

        List<IpFinalBill> activeBills = bills.stream()
            .filter(b -> !"CANCELLED".equalsIgnoreCase(b.getStatus()))
            .toList();
        BigDecimal totalBillDiscounts = activeBills.stream()
            .map(b -> safe(b.getDiscountAmount()).add(safe(b.getCharityAmount())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalBillSponsor = activeBills.stream()
            .map(b -> safe(b.getSponsorAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalBilledNet = activeBills.stream()
            .map(b -> safe(b.getNetAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalNetCharges = unbilledGross.add(totalBilledNet);
        BigDecimal totalPatientLiability = totalNetCharges.subtract(totalBillSponsor).max(BigDecimal.ZERO);
        BigDecimal alreadyAdjusted = activeBills.stream()
            .map(b -> safe(b.getAdvanceAdjusted()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalFinalBillDue = activeBills.stream()
            .map(b -> safe(b.getDueAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAdv = advances.stream()
            .filter(a -> !a.isCancelled() && "ADVANCE".equalsIgnoreCase(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalSettlementsPaid = advances.stream()
            .filter(a -> !a.isCancelled() && "SETTLEMENT".equalsIgnoreCase(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRefund = advances.stream()
            .filter(a -> !a.isCancelled() && "REFUND".equalsIgnoreCase(a.getEntryType()))
            .map(IpAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netAdv = totalAdv.subtract(totalRefund);
        BigDecimal availableAdvance = netAdv.subtract(alreadyAdjusted).max(BigDecimal.ZERO);

        BigDecimal totalCollected = netAdv.add(totalSettlementsPaid);
        BigDecimal diff = totalPatientLiability.subtract(totalCollected);
        BigDecimal estDue = diff.compareTo(BigDecimal.ZERO) > 0 ? diff : BigDecimal.ZERO;
        BigDecimal estRefund = diff.compareTo(BigDecimal.ZERO) < 0 ? diff.abs() : BigDecimal.ZERO;

        return new IpBillingLedgerResponse(
            adm.getId(),
            adm.getIpid(),
            adm.getPmrn(),
            adm.getOpid(),
            formatPatientName(p),
            p.getAge(),
            p.getAgeUnit(),
            p.getGender(),
            adm.getMobileNumber(),
            adm.getStatus(),
            adm.getWardName(),
            adm.getBedNumber(),
            adm.getBedType(),
            adm.getSpecialization(),
            adm.getDoctor(),
            adm.getAdmitDateTime(),
            unbilledGross,
            billedGross,
            totalGross,
            totalAdv,
            totalRefund,
            netAdv,
            estDue,
            estRefund,
            charges.stream().map(c -> IpChargeDto.from(c, billNoById)).toList(),
            advances.stream().map(IpAdvanceDto::from).toList(),
            bills.stream().map(IpFinalBillDto::from).toList(),
            summary != null && summary.isBillingCleared(),
            summary != null ? summary.getSummaryCode() : null,
            summary != null ? summary.getStatus() : null,
            adm.getFeeType(),
            totalBillDiscounts,
            totalBillSponsor,
            totalNetCharges,
            totalSettlementsPaid,
            availableAdvance,
            totalFinalBillDue
        );
    }

    private static BigDecimal safe(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
