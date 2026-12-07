package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record MedicineMasterRequest(
    @NotBlank @Size(max = 32) String itemCode,
    @NotBlank @Size(max = 160) String name,
    @Size(max = 160) String genericName,
    @NotBlank @Size(max = 40) String category,
    @Size(max = 120) String manufacturer,
    @Size(max = 24) String hsnCode,
    @DecimalMin("0.00") BigDecimal gstPercent,
    @Size(max = 24) String scheduleType,
    @Size(max = 24) String unitName,
    @Min(1) Integer packSize,
    @Min(0) Integer reorderLevel,
    @DecimalMin("0.00") BigDecimal mrp,
    @DecimalMin("0.00") BigDecimal defaultSaleRate
) {}
