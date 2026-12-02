package com.hospital.management.dto;

import java.util.List;

public record RegistrationReportResponse(
    String reportType,
    String dataSource,
    String groupBy,
    long totalCount,
    long newCount,
    long oldCount,
    long newMaleCount,
    long newFemaleCount,
    long oldMaleCount,
    long oldFemaleCount,
    long actualCount,
    long systemCount,
    long uniquePatientCount,
    List<ConsultationSummaryRow> consultationBreakdown,
    List<ReportItemResponse> records
) {
    public RegistrationReportResponse(
        String reportType,
        String dataSource,
        String groupBy,
        long totalCount,
        long newCount,
        long oldCount,
        long actualCount,
        long systemCount,
        long uniquePatientCount,
        List<ConsultationSummaryRow> consultationBreakdown,
        List<ReportItemResponse> records
    ) {
        this(
            reportType, dataSource, groupBy, totalCount, newCount, oldCount,
            0, 0, 0, 0,
            actualCount, systemCount, uniquePatientCount, consultationBreakdown, records
        );
    }
}
