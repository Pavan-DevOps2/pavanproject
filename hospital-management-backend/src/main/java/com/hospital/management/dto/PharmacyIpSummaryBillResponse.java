package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PharmacyIpSummaryBillResponse(
    Long ipAdmissionId,
    String ipid,
    String pmrn,
    String patientName,
    String mobileNumber,
    String wardName,
    String bedNumber,
    String doctorName,
    String admissionStatus,
    LocalDateTime admissionDate,
    int totalBillsCount,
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
    BigDecimal refundableAdvanceBalance,
    List<SummaryLineItem> consolidatedItems,
    List<PharmacySaleResponse> bills,
    List<PharmacyIpAdvanceResponse> advances,
    List<PharmacyPaymentResponse> payments
) {
    public record SummaryLineItem(
        String billNo,
        LocalDate billDate,
        String itemCode,
        String medicineName,
        String batchNo,
        LocalDate expiryDate,
        int netQty,
        BigDecimal unitPrice,
        BigDecimal gstPercent,
        BigDecimal taxAmount,
        BigDecimal lineTotal
    ) {}
}
