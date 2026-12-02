package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record LabTestRequest(
    @NotBlank(message = "Test code is required")
    @Size(max = 32, message = "Test code must be at most 32 characters")
    String testCode,

    @NotBlank(message = "Test name is required")
    @Size(max = 160, message = "Test name must be at most 160 characters")
    String testName,

    @NotNull(message = "Department is required")
    Long departmentId,

    @Size(max = 80, message = "Test category must be at most 80 characters")
    String testCategory,

    @NotBlank(message = "Test type is required")
    String testType,

    Long defaultSampleTypeId,

    @NotNull(message = "Turnaround time is required")
    @Min(value = 1, message = "Turnaround time must be at least 1 hour")
    Integer tatHours,

    @NotNull(message = "Test price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Test price cannot be negative")
    BigDecimal testPrice,

    Boolean outsourced,

    Boolean active
) {}
