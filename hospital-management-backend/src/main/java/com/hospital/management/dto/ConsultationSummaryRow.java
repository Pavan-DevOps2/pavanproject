package com.hospital.management.dto;

public record ConsultationSummaryRow(
    String groupKey,
    long totalCount,
    long newCount,
    long oldCount,
    long newMaleCount,
    long newFemaleCount,
    long oldMaleCount,
    long oldFemaleCount,
    long uniquePatients
) {
    public ConsultationSummaryRow(String groupKey, long totalCount, long newCount, long oldCount, long uniquePatients) {
        this(groupKey, totalCount, newCount, oldCount, 0, 0, 0, 0, uniquePatients);
    }
}
