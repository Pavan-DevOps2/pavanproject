package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDietOrder;
import java.time.LocalDateTime;

public record IpDietOrderResponse(
    Long id,
    String dietCode,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    String dietType,
    boolean npo,
    String allergiesAndRestrictions,
    Integer caloriesTarget,
    String orderedBy,
    LocalDateTime startDateTime,
    LocalDateTime endDateTime,
    String status,
    String instructions,
    String createdBy,
    boolean nurseAcknowledged,
    String acknowledgedByNurse,
    LocalDateTime acknowledgedAt
) {
    public static IpDietOrderResponse from(IpDietOrder d) {
        IpAdmission adm = d.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new IpDietOrderResponse(
            d.getId(),
            d.getDietCode(),
            d.getIpid(),
            d.getPmrn(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            d.getDietType(),
            d.isNpo(),
            d.getAllergiesAndRestrictions(),
            d.getCaloriesTarget(),
            d.getOrderedBy(),
            d.getStartDateTime(),
            d.getEndDateTime(),
            d.getStatus(),
            d.getInstructions(),
            d.getCreatedBy(),
            d.isNurseAcknowledged(),
            d.getAcknowledgedByNurse(),
            d.getAcknowledgedAt()
        );
    }
}
