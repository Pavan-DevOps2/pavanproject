package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.NursingCareTask;
import java.time.LocalDateTime;

public record NursingTaskResponse(
    Long id,
    Long carePlanId,
    String carePlanCode,
    String ipid,
    String patientName,
    String wardName,
    String bedNumber,
    String taskCategory,
    String title,
    String instructions,
    String priority,
    String frequency,
    LocalDateTime dueAt,
    boolean overdue,
    String status,
    String assignedNurse,
    String completedBy,
    LocalDateTime completedAt,
    String completionNotes,
    Long sourceRoundId,
    String orderedByDoctor
) {
    public static NursingTaskResponse from(NursingCareTask t) {
        IpAdmission adm = t.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        boolean isOpen = "PENDING".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus());
        boolean overdue = isOpen && t.getDueAt() != null && t.getDueAt().isBefore(LocalDateTime.now());
        return new NursingTaskResponse(
            t.getId(),
            t.getCarePlan() != null ? t.getCarePlan().getId() : null,
            t.getCarePlan() != null ? t.getCarePlan().getPlanCode() : null,
            t.getIpid(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            t.getTaskCategory(),
            t.getTitle(),
            t.getInstructions(),
            t.getPriority(),
            t.getFrequency(),
            t.getDueAt(),
            overdue,
            t.getStatus(),
            t.getAssignedNurse(),
            t.getCompletedBy(),
            t.getCompletedAt(),
            t.getCompletionNotes(),
            t.getSourceRoundId(),
            t.getOrderedByDoctor()
        );
    }
}
