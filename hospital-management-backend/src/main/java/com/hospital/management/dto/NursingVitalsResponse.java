package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.NursingVitalsRecord;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NursingVitalsResponse(
    Long id,
    String ipid,
    String patientName,
    String wardName,
    String bedNumber,
    LocalDateTime recordedAt,
    String shift,
    BigDecimal tempF,
    Integer pulseBpm,
    Integer bpSystolic,
    Integer bpDiastolic,
    Integer respRate,
    Integer spo2Pct,
    Integer bloodSugarMgDl,
    Integer painScore,
    Integer gcsScore,
    Integer intakeMl,
    Integer outputMl,
    String alertFlag,
    Integer mewsScore,
    String recordedByNurse,
    String notes
) {
    public static NursingVitalsResponse from(NursingVitalsRecord v) {
        IpAdmission adm = v.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new NursingVitalsResponse(
            v.getId(),
            v.getIpid(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            v.getRecordedAt(),
            v.getShift(),
            v.getTempF(),
            v.getPulseBpm(),
            v.getBpSystolic(),
            v.getBpDiastolic(),
            v.getRespRate(),
            v.getSpo2Pct(),
            v.getBloodSugarMgDl(),
            v.getPainScore(),
            v.getGcsScore(),
            v.getIntakeMl(),
            v.getOutputMl(),
            v.getAlertFlag(),
            v.getMewsScore(),
            v.getRecordedByNurse(),
            v.getNotes()
        );
    }
}
