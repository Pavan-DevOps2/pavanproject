package com.hospital.management.dto;

public record ConsultationSummaryRow(
    String groupKey,
    long totalCount,
    long newCount,
    long oldCount,
    long uniquePatients
) {}
