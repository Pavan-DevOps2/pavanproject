package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MedicineStockBatchResponse(
    Long id,
    Long medicineId,
    String itemCode,
    String medicineName,
    String genericName,
    String category,
    String unitName,
    Long supplierId,
    String supplierName,
    String invoiceNo,
    LocalDate receivedDate,
    String batchNo,
    LocalDate expiryDate,
    Integer receivedQty,
    Integer availableQty,
    BigDecimal purchaseRate,
    BigDecimal mrp,
    BigDecimal saleRate,
    BigDecimal gstPercent,
    boolean expired,
    boolean expiringSoon,
    boolean active
) {}
