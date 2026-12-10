package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import java.time.LocalDateTime;

public record IpRoundResponse(
    Long id,
    String roundCode,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    LocalDateTime roundDateTime,
    String roundType,
    String doctorName,
    String severityFlag,
    String subjectiveFindings,
    String objectiveFindings,
    String assessment,
    String planAndAdvice,
    String medications,
    String createdBy,
    LocalDateTime createdAt,
    boolean nurseAcknowledged,
    String acknowledgedByNurse,
    LocalDateTime acknowledgedAt,
    String acknowledgementNotes
) {
    public static IpRoundResponse from(IpDailyRoundNote n) {
        IpAdmission adm = n.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new IpRoundResponse(
            n.getId(),
            n.getRoundCode(),
            n.getIpid(),
            n.getPmrn(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            n.getRoundDateTime(),
            n.getRoundType(),
            n.getDoctorName(),
            n.getSeverityFlag(),
            n.getSubjectiveFindings(),
            n.getObjectiveFindings(),
            n.getAssessment(),
            n.getPlanAndAdvice(),
            n.getMedications(),
            n.getCreatedBy(),
            n.getCreatedAt(),
            n.isNurseAcknowledged(),
            n.getAcknowledgedByNurse(),
            n.getAcknowledgedAt(),
            n.getAcknowledgementNotes()
        );
    }
}
