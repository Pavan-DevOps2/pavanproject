package com.hospital.management.dto;

import com.hospital.management.entity.Address;
import com.hospital.management.entity.Patient;
import java.math.BigDecimal;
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
    String ageUnit,
    String gender,
    LocalDate dateOfBirth,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    BigDecimal consultationFee,
    BigDecimal charity,
    BigDecimal netAmount,
    String caseType,
    String fatherName,
    String motherName,
    String mobileNumber,
    String religion,
    String address,
    String area,
    String locality,
    String village,
    String mandal,
    String district,
    String city,
    String state,
    String country,
    String pin,
    String remarks,
    String aadharNumber,
    String abhaId,
    String maritalStatus,
    boolean mlc,
    String mlcNumber,
    String dataSource,
    LocalDateTime createdAt,
    List<ConsultationResponse> consultations
) {
    public static PatientResponse from(Patient p, List<ConsultationResponse> consultations) {
        Address addr = p.getAddressRecord();
        String locality = addr != null && addr.getLocality() != null ? addr.getLocality() : p.getArea();
        String village = addr != null ? addr.getVillage() : null;
        String mandal = addr != null ? addr.getMandal() : null;
        String district = addr != null && addr.getDistrict() != null ? addr.getDistrict() : p.getCity();
        String state = addr != null && addr.getState() != null ? addr.getState() : p.getState();
        String country = addr != null && addr.getCountry() != null ? addr.getCountry() : p.getCountry();
        String pin = addr != null ? addr.getPin() : null;
        String mobile = addr != null && addr.getMobileNumber() != null ? addr.getMobileNumber() : p.getMobileNumber();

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
            p.getAgeUnit() != null ? p.getAgeUnit() : "Y",
            p.getGender(),
            p.getDateOfBirth(),
            p.getPatientType(),
            p.getSpecialization(),
            p.getDoctor(),
            p.getUnitName(),
            p.getFeeType(),
            p.getConsultationFee(),
            p.getCharity(),
            p.getNetAmount(),
            p.getCaseType(),
            p.getFatherName(),
            p.getMotherName(),
            mobile,
            p.getReligion(),
            addr != null && addr.getAddressLine() != null ? addr.getAddressLine() : p.getAddress(),
            p.getArea(),
            locality,
            village,
            mandal,
            district,
            p.getCity(),
            state,
            country,
            pin,
            p.getRemarks(),
            p.getAadharNumber(),
            p.getAbhaId(),
            p.getMaritalStatus(),
            Boolean.TRUE.equals(p.getMlc()),
            p.getMlcNumber(),
            p.getDataSource() != null ? p.getDataSource() : "ACTUAL",
            p.getCreatedAt(),
            consultations
        );
    }
}
