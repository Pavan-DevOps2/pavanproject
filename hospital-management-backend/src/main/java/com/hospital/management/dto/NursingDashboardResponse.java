package com.hospital.management.dto;

import java.time.LocalDateTime;
import java.util.List;

public record NursingDashboardResponse(
    long admittedCount,
    long todayDischargedCount,
    long pendingTasksCount,
    long overdueTasksCount,
    long dueMedsCount,
    long criticalVitalsCount,
    long activeNpoCount,
    List<WardPatientBoardItem> patients
) {
    public record WardPatientBoardItem(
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
        String activeDietType,
        boolean npo,
        long openTasksCount,
        long dueMedsTodayCount,
        String latestVitalsSummary,
        String latestAlertFlag
    ) {}
}
