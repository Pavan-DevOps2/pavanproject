package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDietMealLog;
import com.hospital.management.entity.IpDietOrder;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record IpDietMealLogResponse(
    Long id,
    Long dietOrderId,
    String dietCode,
    String ipid,
    String patientName,
    String wardName,
    String bedNumber,
    String dietType,
    boolean npo,
    String allergiesAndRestrictions,
    LocalDate mealDate,
    String mealSlot,
    String deliveryStatus,
    LocalDateTime servedAt,
    String servedBy,
    String notes,
    String intakePercent,
    String toleranceNotes
) {
    public static IpDietMealLogResponse from(IpDietMealLog m) {
        IpDietOrder d = m.getDietOrder();
        IpAdmission adm = d.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new IpDietMealLogResponse(
            m.getId(),
            d.getId(),
            d.getDietCode(),
            m.getIpid(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            d.getDietType(),
            d.isNpo(),
            d.getAllergiesAndRestrictions(),
            m.getMealDate(),
            m.getMealSlot(),
            m.getDeliveryStatus(),
            m.getServedAt(),
            m.getServedBy(),
            m.getNotes(),
            m.getIntakePercent(),
            m.getToleranceNotes()
        );
    }
}
