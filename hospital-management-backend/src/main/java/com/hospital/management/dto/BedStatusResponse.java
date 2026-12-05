package com.hospital.management.dto;

import java.time.LocalDateTime;
import java.util.List;

public record BedStatusResponse(
    long totalBeds,
    long availableBeds,
    long occupiedBeds,
    long toBeAvailableBeds,
    long cleaningBeds,
    long maintenanceBeds,
    List<WardSummary> wards,
    List<BedItem> beds
) {
    public record WardSummary(
        String wardName,
        String specialization,
        long total,
        long available,
        long occupied,
        long toBeAvailable,
        long cleaning,
        long maintenance
    ) {}

    public record BedItem(
        Long id,
        String wardName,
        String bedNumber,
        String bedType,
        String status,
        String currentIpid,
        String patientName,
        String pmrn,
        LocalDateTime admitDateTime,
        String doctor,
        String specialization
    ) {}
}
