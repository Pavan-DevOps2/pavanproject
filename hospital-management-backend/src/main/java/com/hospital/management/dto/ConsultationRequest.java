package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;

public record ConsultationRequest(
    @NotBlank(message = "Patient type is required") String patientType,
    @NotBlank(message = "Specialization is required") String specialization,
    @NotBlank(message = "Doctor is required") String doctor,
    @NotBlank(message = "Unit is required") String unitName,
    String feeType,
    String caseType
) {}
