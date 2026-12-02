package com.hospital.management.dto;

import java.util.List;

public record BulkIpSummaryResponse(
    long totalEligibleMale,
    long totalEligibleFemale,
    long totalAvailableBeds,
    List<DepartmentAvailability> departments
) {
    public record DepartmentAvailability(
        String department,
        long eligibleOpMale,
        long eligibleOpFemale,
        long availableMaleBeds,
        long availableFemaleBeds,
        long availableTotalBeds
    ) {}
}
