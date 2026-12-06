package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.NursingCarePlan;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record NursingCarePlanResponse(
    Long id,
    String planCode,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    String nursingDiagnosis,
    String expectedGoal,
    String interventions,
    String priority,
    LocalDate targetDate,
    String status,
    String createdByNurse,
    LocalDateTime createdAt
) {
    public static NursingCarePlanResponse from(NursingCarePlan p) {
        IpAdmission adm = p.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new NursingCarePlanResponse(
            p.getId(),
            p.getPlanCode(),
            p.getIpid(),
            p.getPmrn(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            p.getNursingDiagnosis(),
            p.getExpectedGoal(),
            p.getInterventions(),
            p.getPriority(),
            p.getTargetDate(),
            p.getStatus(),
            p.getCreatedByNurse(),
            p.getCreatedAt()
        );
    }
}
