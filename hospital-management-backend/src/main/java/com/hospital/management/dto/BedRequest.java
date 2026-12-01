package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;

public record BedRequest(
    @NotBlank(message = "Ward is required") String wardName,
    @NotBlank(message = "Bed number is required") String bedNumber,
    @NotBlank(message = "Bed type is required") String bedType
) {}
