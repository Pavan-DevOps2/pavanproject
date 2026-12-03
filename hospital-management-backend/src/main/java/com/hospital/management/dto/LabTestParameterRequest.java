package com.hospital.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabTestParameterRequest(
    @NotBlank(message = "Parameter code is required")
    @Size(max = 40, message = "Parameter code must be at most 40 characters")
    String parameterCode,

    @NotBlank(message = "Parameter name is required")
    @Size(max = 140, message = "Parameter name must be at most 140 characters")
    String parameterName,

    @Size(max = 100, message = "Group header must be at most 100 characters")
    String groupHeader,

    @Size(max = 48, message = "Unit must be at most 48 characters")
    String unit,

    @NotBlank(message = "Data type is required")
    String dataType,

    @Size(max = 500, message = "Allowed options must be at most 500 characters")
    String allowedOptions,

    @Min(value = 0, message = "Decimal places cannot be negative")
    Integer decimalPlaces,

    @Min(value = 1, message = "Display order must be at least 1")
    Integer displayOrder,

    Boolean required,

    Boolean active
) {}
