package com.hospital.management.dto;

import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import java.time.LocalDate;

public record OpLookupResponse(
    Long patientId,
    String opid,
    String pmrn,
    LocalDate registrationDate,
    String title,
    String firstName,
    String middleName,
    String lastName,
    Integer age,
    String gender,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    String fatherName,
    String maritalStatus,
    String aadharNumber,
    String abhaId,
    Boolean mlc,
    String mlcNumber,
    String mobileNumber,
    String address,
    String area,
    String city,
    String state,
    String country
) {
    public static OpLookupResponse from(OpConsultation c) {
        Patient p = c.getPatient();
        return new OpLookupResponse(
            p.getId(),
            c.getOpid(),
            p.getPmrn(),
            c.getRegistrationDate(),
            p.getTitle(),
            p.getFirstName(),
            p.getMiddleName(),
            p.getLastName(),
            p.getAge(),
            p.getGender(),
            c.getPatientType(),
            c.getSpecialization(),
            c.getDoctor(),
            c.getUnitName(),
            c.getFeeType(),
            p.getFatherName(),
            p.getMaritalStatus(),
            p.getAadharNumber(),
            p.getAbhaId(),
            Boolean.TRUE.equals(p.getMlc()),
            p.getMlcNumber(),
            p.getMobileNumber(),
            p.getAddress(),
            p.getArea(),
            p.getCity(),
            p.getState(),
            p.getCountry()
        );
    }
}
