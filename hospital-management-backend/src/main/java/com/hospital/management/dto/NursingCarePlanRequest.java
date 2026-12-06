package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record NursingCarePlanRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    @NotBlank(message = "Nursing diagnosis is required")
    String nursingDiagnosis,
    String expectedGoal,
    String interventions,
    String priority,
    LocalDate targetDate
) {}
