package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ServiceMasterRequest(
    @NotBlank(message = "Service code is required")
    @Size(max = 32, message = "Service code must be at most 32 characters")
    String code,

    @NotBlank(message = "Service name is required")
    @Size(max = 160, message = "Service name must be at most 160 characters")
    String name,

    @NotNull(message = "Service category is required")
    Long categoryId,

    Long labTestId,

    @NotNull(message = "OP rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "OP rate cannot be negative")
    BigDecimal opRate,

    @NotNull(message = "IP General rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "IP General rate cannot be negative")
    BigDecimal ipGeneralRate,

    @NotNull(message = "IP Special rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "IP Special rate cannot be negative")
    BigDecimal ipSpecialRate,

    @NotNull(message = "IP ICU rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "IP ICU rate cannot be negative")
    BigDecimal ipIcuRate,

    @DecimalMin(value = "0.0", inclusive = true, message = "Tax cannot be negative")
    BigDecimal taxPercent,

    String feeType,

    Boolean active
) {}
