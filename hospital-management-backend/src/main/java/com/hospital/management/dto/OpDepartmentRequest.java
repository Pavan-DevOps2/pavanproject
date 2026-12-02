package com.hospital.management.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record OpDepartmentRequest(
    @NotBlank(message = "OP department name is required") String name,
    String code,
    String doctors,
    @Min(value = 0, message = "Min age must be at least 0")
    @Max(value = 125, message = "Min age cannot exceed 125")
    Integer minAge,
    @Min(value = 1, message = "Max age must be at least 1")
    @Max(value = 125, message = "Max age cannot exceed 125")
    Integer maxAge,
    Boolean active
) {}
