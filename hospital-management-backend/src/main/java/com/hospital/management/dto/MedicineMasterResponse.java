package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MedicineMasterResponse(
    Long id,
    String itemCode,
    String name,
    String genericName,
    String category,
    String manufacturer,
    String hsnCode,
    BigDecimal gstPercent,
    String scheduleType,
    String unitName,
    Integer packSize,
    Integer reorderLevel,
    BigDecimal mrp,
    BigDecimal defaultSaleRate,
    Integer totalAvailableQty,
    boolean lowStock,
    boolean active,
    LocalDateTime updatedAt
) {}
