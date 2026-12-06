package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record MedicationOrderRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    @NotBlank(message = "Drug name is required")
    String drugName,
    @NotBlank(message = "Dose is required")
    String dose,
    String route,
    String frequency,
    String scheduleTimes,
    String orderedByDoctor,
    LocalDate startDate,
    LocalDate endDate,
    String instructions
) {}
