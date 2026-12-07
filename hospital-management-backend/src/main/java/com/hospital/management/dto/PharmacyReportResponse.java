package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PharmacyReportResponse(
    LocalDate fromDate,
    LocalDate toDate,
    long totalBills,
    long opBills,
    long ipIssues,
    BigDecimal grossTotal,
    BigDecimal discountTotal,
    BigDecimal taxTotal,
    BigDecimal netTotal,
    BigDecimal paidTotal,
    BigDecimal dueTotal,
    List<GstSlabRow> gstSummary,
    List<PharmacySaleResponse> sales,
    List<MedicineMasterResponse> lowStockMedicines,
    List<MedicineStockBatchResponse> expiringBatches
) {
    public record GstSlabRow(
        BigDecimal gstPercent,
        BigDecimal taxableAmount,
        BigDecimal taxAmount,
        BigDecimal totalAmount
    ) {}
}
