package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record ConsultationRequest(
    @NotBlank(message = "Patient type is required") String patientType,
    @NotBlank(message = "Specialization is required") String specialization,
    @NotBlank(message = "Doctor is required") String doctor,
    @NotBlank(message = "Unit is required") String unitName,
    String feeType,
    @DecimalMin(value = "0.00", message = "Con. fee cannot be negative") BigDecimal consultationFee,
    @DecimalMin(value = "0.00", message = "Charity cannot be negative") BigDecimal charity,
    String caseType
) {}
