package com.hospital.management.dto;

import java.util.List;

public record RegistrationReportResponse(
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
) {}
