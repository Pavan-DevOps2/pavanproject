package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;

public record LabVerifyTestRequest(
    @NotBlank(message = "Verifier name is required")
    String verifiedBy,
    String pathologistNote
) {}
