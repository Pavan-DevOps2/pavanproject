package com.hospital.management.dto;

import java.util.List;

public record IpReportResponse(
    String classification,
    String viewMode,
    long totalCount,
    long admittedCount,
    long dischargedCount,
    long cancelledCount,
    List<IpReportSummaryRow> summaryRows,
    List<IpAdmissionResponse> detailRows
) {
    public record IpReportSummaryRow(
        String label,
        long admittedCount,
        long dischargedCount,
        long cancelledCount,
        long totalCount
    ) {}
}
