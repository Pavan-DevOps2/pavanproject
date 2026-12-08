package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PharmacySaleResponse(
    Long id,
    String billNo,
    String encounterType,
    Long patientId,
    String pmrn,
    String opid,
    String ipid,
    String customerName,
    String customerMobile,
    String doctorName,
    LocalDate billDate,
    BigDecimal grossAmount,
    BigDecimal discountAmount,
    BigDecimal taxAmount,
    BigDecimal netAmount,
    BigDecimal paidAmount,
    BigDecimal advanceAdjusted,
    BigDecimal dueAmount,
    String paymentMode,
    String status,
    String remarks,
    LocalDateTime createdAt,
    String createdBy,
    List<ItemResponse> items
) {
    public record ItemResponse(
        Long id,
        Long medicineId,
        String itemCode,
        String medicineName,
        Long batchId,
        String batchNo,
        LocalDate expiryDate,
        Integer quantity,
        Integer returnedQty,
        BigDecimal unitPrice,
        BigDecimal gstPercent,
        BigDecimal taxAmount,
        BigDecimal lineTotal,
        Long billedIpChargeId
    ) {}
}
