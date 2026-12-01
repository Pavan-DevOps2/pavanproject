package com.hospital.management.dto;

import com.hospital.management.entity.Patient;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PatientResponse(
    Long id,
    String pmrn,
    String opid,
    LocalDate registrationDate,
    String title,
    String firstName,
    String middleName,
    String lastName,
    Integer age,
    String gender,
    LocalDate dateOfBirth,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    String caseType,
    String fatherName,
    String motherName,
    String mobileNumber,
    String religion,
    String address,
    String area,
    String city,
    String state,
    String country,
    String remarks,
    String dataSource,
    LocalDateTime createdAt,
    List<ConsultationResponse> consultations
) {
    public static PatientResponse from(Patient p, List<ConsultationResponse> consultations) {
        return new PatientResponse(
            p.getId(),
            p.getPmrn(),
            p.getOpid(),
            p.getRegistrationDate(),
            p.getTitle(),
            p.getFirstName(),
            p.getMiddleName(),
            p.getLastName(),
            p.getAge(),
            p.getGender(),
            p.getDateOfBirth(),
            p.getPatientType(),
            p.getSpecialization(),
            p.getDoctor(),
            p.getUnitName(),
            p.getFeeType(),
            p.getCaseType(),
            p.getFatherName(),
            p.getMotherName(),
            p.getMobileNumber(),
            p.getReligion(),
            p.getAddress(),
            p.getArea(),
            p.getCity(),
            p.getState(),
            p.getCountry(),
            p.getRemarks(),
            p.getDataSource() != null ? p.getDataSource() : "ACTUAL",
            p.getCreatedAt(),
            consultations
        );
    }
}
