package com.hospital.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record IpDashboardResponse(
    LocalDate fromDate,
    LocalDate toDate,
    String dataSource,
    long totalAdmissions,
    long uniquePatientCount,
    long activeAdmittedCount,
    long periodActiveCount,
    long dischargedInPeriodCount,
    long cancelledInPeriodCount,
    long maleCount,
    long femaleCount,
    long otherCount,
    long actualCount,
    long systemCount,
    Long previousTotalAdmissions,
    long emergencyCount,
    long mlcCount,
    long abhaLinkedCount,
    long aadharLinkedCount,
    long highFallRiskActiveCount,
    long isolationActiveCount,
    long totalBeds,
    long availableBeds,
    long occupiedBeds,
    long toBeAvailableBeds,
    long cleaningBeds,
    long maintenanceBeds,
    long pendingAdvisedCount,
    List<AdvisedAdmissionRow> advisedAdmissions,
    List<WardBedSummaryRow> wardOccupancy,
    List<GroupBreakdownRow> specializationBreakdown,
    List<DoctorUnitRow> doctorUnitBreakdown,
    List<GroupBreakdownRow> wardBreakdown,
    List<GroupBreakdownRow> admissionTypeBreakdown,
    List<GroupBreakdownRow> patientTypeBreakdown,
    List<DailyTrendRow> dailyTrend
) {
    public record AdvisedAdmissionRow(
        String opid,
        Long patientId,
        String pmrn,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String doctor,
        String specialization,
        String unitName,
        LocalDate registrationDate,
        LocalDateTime advisedAt,
        String provisionalDiagnosis,
        String admissionAdviceNotes,
        boolean alreadyAdmitted,
        String existingIpid
    ) {}

    public record WardBedSummaryRow(
        String wardName,
        String specialization,
        long total,
        long available,
        long occupied,
        long toBeAvailable,
        long cleaning,
        long maintenance
    ) {}

    public record GroupBreakdownRow(
        String groupKey,
        long totalCount,
        long admittedCount,
        long dischargedCount,
        long cancelledCount,
        long maleCount,
        long femaleCount,
        long uniquePatients
    ) {}

    public record DoctorUnitRow(
        String doctor,
        String specialization,
        String unitName,
        long totalCount,
        long admittedCount,
        long dischargedCount,
        long cancelledCount,
        long maleCount,
        long femaleCount
    ) {}

    public record DailyTrendRow(
        LocalDate date,
        long admittedCount,
        long dischargedCount
    ) {}
}
