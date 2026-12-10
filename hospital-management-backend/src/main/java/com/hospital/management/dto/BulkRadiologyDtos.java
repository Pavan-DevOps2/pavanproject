package com.hospital.management.dto;

import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class BulkRadiologyDtos {
    private BulkRadiologyDtos() {}

    public record StudyOption(
        Long id,
        String studyCode,
        String studyName,
        String modalityType,
        String modalityName
    ) {}

    public record SummaryResponse(
        String encounterType,
        int totalEligible,
        long actualCount,
        long systemCount,
        List<BulkInvestigationSummaryResponse.EncounterCandidate> encounters,
        List<StudyOption> studies
    ) {}

    public record GenerateRequest(
        String encounterType,
        String source,
        LocalDate fromDate,
        LocalDate toDate,
        String specialization,
        String search,
        List<Long> encounterIds,
        @NotEmpty(message = "Select at least one radiology study") List<Long> studyIds,
        Integer count,
        Boolean skipExisting,
        String clinicalIndication,
        String performedBy,
        String reportedBy,
        String verifiedBy,
        LocalDateTime entryDateTime
    ) {}

    public record GenerateResponse(
        String encounterType,
        int encountersProcessed,
        int billsOrChargesCreated,
        int ordersCreated,
        int studiesReported,
        List<RadiologyDtos.OrderResponse> orders
    ) {}
}
