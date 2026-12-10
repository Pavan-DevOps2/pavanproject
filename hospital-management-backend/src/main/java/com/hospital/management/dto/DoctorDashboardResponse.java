package com.hospital.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DoctorDashboardResponse(
    long todayOpCount,
    long admittedCount,
    long criticalAlertsCount,
    long pendingDischargesCount,
    List<OpQueueSummary> todayOpQueue,
    List<IpCensusSummary> admittedPatients,
    List<CriticalAlertItem> criticalAlerts,
    List<PendingDischargeItem> pendingDischarges
) {
    public record OpQueueSummary(
        Long consultationId,
        String opid,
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
        LocalDateTime createdAt,
        String consultationStatus,
        String provisionalDiagnosis,
        boolean admissionAdvised
    ) {}

    public record IpCensusSummary(
        Long admissionId,
        String ipid,
        String pmrn,
        String patientName,
        Integer age,
        String gender,
        String wardName,
        String bedNumber,
        String bedType,
        String doctor,
        String specialization,
        LocalDateTime admitDateTime,
        String provisionalDiagnosis,
        String activeDietType,
        boolean npo,
        String latestVitalsSummary,
        String latestAlertFlag,
        String latestRoundCode,
        String latestRoundSeverity,
        boolean latestRoundAck,
        String pendingDischargeStatus,
        String drugAllergies,
        String fallRiskLevel,
        String isolationPrecautions
    ) {}

    public record CriticalAlertItem(
        String alertType,
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String summary,
        String severity,
        LocalDateTime recordedAt
    ) {}

    public record PendingDischargeItem(
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String doctor,
        String summaryStatus,
        boolean nursingCleared,
        boolean billingCleared,
        boolean pharmacyCleared
    ) {}
}
