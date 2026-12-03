package com.hospital.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabDepartmentRequest(
    @NotBlank(message = "Department code is required")
    @Size(max = 24, message = "Department code must be at most 24 characters")
    String code,

    @NotBlank(message = "Department name is required")
    @Size(max = 120, message = "Department name must be at most 120 characters")
    String name,

    @Size(max = 500, message = "Description must be at most 500 characters")
    String description,

    @Min(value = 0, message = "Display order cannot be negative")
    Integer displayOrder,

    Boolean active
) {}
