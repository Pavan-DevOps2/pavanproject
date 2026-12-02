package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;

public record BulkInvestigationGenerateRequest(
    @NotBlank(message = "Encounter type (OP or IP) is required")
    String encounterType,

    @NotEmpty(message = "Select at least one lab investigation")
    List<Long> testIds,

    List<Long> encounterIds,
    Integer count,
    String source,
    LocalDate fromDate,
    LocalDate toDate,
    String specialization,
    String search,
    Boolean skipExisting,
    String enteredBy,
    String verifiedBy
) {}
