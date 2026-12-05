package com.hospital.management.dto;

import java.util.List;

public record IpReportResponse(
    String classification,
    String viewMode,
    long totalCount,
    long admittedCount,
    long dischargedCount,
    long cancelledCount,
    long actualCount,
    long systemCount,
    long maleCount,
    long femaleCount,
    long admittedMaleCount,
    long admittedFemaleCount,
    long dischargedMaleCount,
    long dischargedFemaleCount,
    List<IpReportSummaryRow> summaryRows,
    List<IpAdmissionResponse> detailRows
) {
    public record IpReportSummaryRow(
        String label,
        long admittedCount,
        long dischargedCount,
        long cancelledCount,
        long maleCount,
        long femaleCount,
        long totalCount
    ) {
        public IpReportSummaryRow(
            String label,
            long admittedCount,
            long dischargedCount,
            long cancelledCount,
            long totalCount
        ) {
            this(label, admittedCount, dischargedCount, cancelledCount, 0, 0, totalCount);
        }
    }
}
