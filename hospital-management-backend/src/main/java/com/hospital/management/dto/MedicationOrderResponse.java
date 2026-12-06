package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MedicationOrderResponse(
    Long id,
    String orderCode,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    String drugName,
    String dose,
    String route,
    String frequency,
    String scheduleTimes,
    String orderedByDoctor,
    LocalDate startDate,
    LocalDate endDate,
    String instructions,
    String status
) {
    public static MedicationOrderResponse from(MedicationOrder m) {
        IpAdmission adm = m.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new MedicationOrderResponse(
            m.getId(),
            m.getOrderCode(),
            m.getIpid(),
            m.getPmrn(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            m.getDrugName(),
            m.getDose(),
            m.getRoute(),
            m.getFrequency(),
            m.getScheduleTimes(),
            m.getOrderedByDoctor(),
            m.getStartDate(),
            m.getEndDate(),
            m.getInstructions(),
            m.getStatus()
        );
    }

    public record MarLogItem(
        Long id,
        Long medicationOrderId,
        String orderCode,
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String drugName,
        String dose,
        String route,
        String frequency,
        String instructions,
        LocalDate scheduledDate,
        String scheduledTimeLabel,
        String actionStatus,
        boolean prn,
        LocalDateTime administeredAt,
        String administeredBy,
        String doseGiven,
        String notes
    ) {
        public static MarLogItem from(MedicationAdministration l) {
            MedicationOrder mo = l.getMedicationOrder();
            IpAdmission adm = l.getIpAdmission();
            String pName = adm != null && adm.getPatient() != null
                ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
                : "";
            return new MarLogItem(
                l.getId(),
                mo.getId(),
                mo.getOrderCode(),
                l.getIpid(),
                pName,
                adm != null ? adm.getWardName() : null,
                adm != null ? adm.getBedNumber() : null,
                mo.getDrugName(),
                mo.getDose(),
                mo.getRoute(),
                mo.getFrequency(),
                mo.getInstructions(),
                l.getScheduledDate(),
                l.getScheduledTimeLabel(),
                l.getActionStatus(),
                l.isPrn(),
                l.getAdministeredAt(),
                l.getAdministeredBy(),
                l.getDoseGiven(),
                l.getNotes()
            );
        }
    }
}
