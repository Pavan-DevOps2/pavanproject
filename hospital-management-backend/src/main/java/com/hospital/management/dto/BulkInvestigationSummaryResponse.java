package com.hospital.management.dto;

import java.time.LocalDate;
import java.util.List;

public record BulkInvestigationSummaryResponse(
    String encounterType,
    long totalEligible,
    long actualCount,
    long systemCount,
    List<EncounterCandidate> encounters,
    List<InvestigationOption> investigations
) {
    public record EncounterCandidate(
        Long encounterId,
        Long patientId,
        String pmrn,
        String encounterNo,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String specialization,
        String doctor,
        String wardName,
        String bedNumber,
        String dataSource,
        LocalDate encounterDate,
        boolean hasExistingLabOrder
    ) {}

    public record InvestigationOption(
        Long testId,
        String testCode,
        String testName,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String testType
    ) {}
}
