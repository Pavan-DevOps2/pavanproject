package com.hospital.management.dto;

import java.time.LocalDateTime;

public record MedicineStockMovementResponse(
    Long id,
    Long medicineId,
    String itemCode,
    String medicineName,
    Long batchId,
    String batchNo,
    String movementType,
    Integer qtyChange,
    Integer balanceAfter,
    String referenceCode,
    String remarks,
    LocalDateTime movedAt,
    String movedBy
) {}
