package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record IpDischargeSummaryRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    String admissionDiagnosis,
    String finalDiagnosis,
    String hospitalCourse,
    String proceduresPerformed,
    String conditionOnDischarge,
    String dischargeType,
    String dischargeMedications,
    String dietAndActivityAdvice,
    LocalDate followUpDate,
    String followUpInstructions,
    Boolean nursingCleared,
    Boolean billingCleared,
    Boolean pharmacyCleared,
    String remarks
) {}
