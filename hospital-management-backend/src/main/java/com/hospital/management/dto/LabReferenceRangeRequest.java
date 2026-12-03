package com.hospital.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LabReferenceRangeRequest(
    @NotBlank(message = "Gender scope is required")
    String gender,

    @Min(value = 0, message = "Min age days cannot be negative")
    Integer minAgeDays,

    @Min(value = 0, message = "Max age days cannot be negative")
    Integer maxAgeDays,

    BigDecimal normalLow,
    BigDecimal normalHigh,
    BigDecimal criticalLow,
    BigDecimal criticalHigh,

    @Size(max = 160, message = "Display range must be at most 160 characters")
    String displayRange,

    @Size(max = 120, message = "Method name must be at most 120 characters")
    String methodName,

    LocalDate effectiveFrom,
    LocalDate effectiveTo,

    @Size(max = 300, message = "Applicable conditions must be at most 300 characters")
    String applicableConditions,

    Boolean approved,

    @Size(max = 80, message = "Approved by must be at most 80 characters")
    String approvedBy,

    Boolean active
) {}
