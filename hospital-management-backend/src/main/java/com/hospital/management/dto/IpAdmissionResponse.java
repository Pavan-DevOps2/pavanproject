package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.Patient;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record IpAdmissionResponse(
    Long id,
    String ipid,
    Long patientId,
    String opid,
    String pmrn,
    LocalDateTime admitDateTime,
    LocalDateTime dischargeDateTime,
    String status,
    String unitName,
    String specialization,
    String subDepartment,
    String doctor,
    String patientType,
    String admissionType,
    String feeType,
    String bedType,
    String wardName,
    String bedNumber,
    String title,
    String firstName,
    String middleName,
    String lastName,
    String patientName,
    Integer age,
    String gender,
    String husbandName,
    String fatherName,
    String nextOfKin,
    String nationality,
    String heightCm,
    String weightKg,
    String maritalStatus,
    String aadharNumber,
    String abhaId,
    Boolean mlc,
    String mlcNumber,
    String mobileNumber,
    String emergencyContact,
    String address,
    String area,
    String city,
    String state,
    String country,
    String remarks,
    String dataSource,
    LocalDateTime createdAt,
    String drugAllergies,
    String foodAllergies,
    String fallRiskLevel,
    String isolationPrecautions,
    String codeStatus
) {
    public IpAdmissionResponse(
        Long id, String ipid, Long patientId, String opid, String pmrn,
        LocalDateTime admitDateTime, LocalDateTime dischargeDateTime, String status,
        String unitName, String specialization, String subDepartment, String doctor,
        String patientType, String admissionType, String feeType, String bedType,
        String wardName, String bedNumber, String title, String firstName, String middleName,
        String lastName, String patientName, Integer age, String gender,
        String husbandName, String fatherName, String nextOfKin, String nationality,
        String heightCm, String weightKg, String maritalStatus, String aadharNumber,
        String abhaId, Boolean mlc, String mlcNumber, String mobileNumber,
        String emergencyContact, String address, String area, String city,
        String state, String country, String remarks, String dataSource, LocalDateTime createdAt
    ) {
        this(
            id, ipid, patientId, opid, pmrn, admitDateTime, dischargeDateTime, status,
            unitName, specialization, subDepartment, doctor, patientType, admissionType,
            feeType, bedType, wardName, bedNumber, title, firstName, middleName, lastName,
            patientName, age, gender, husbandName, fatherName, nextOfKin, nationality,
            heightCm, weightKg, maritalStatus, aadharNumber, abhaId, mlc, mlcNumber,
            mobileNumber, emergencyContact, address, area, city, state, country,
            remarks, dataSource, createdAt, null, null, "LOW", "NONE", "FULL"
        );
    }

    public static IpAdmissionResponse from(IpAdmission a) {
        Patient p = a.getPatient();
        String fullName = Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));

        String drugAllergies = a.getDrugAllergies() != null ? a.getDrugAllergies() : p.getDrugAllergies();
        String foodAllergies = a.getFoodAllergies() != null ? a.getFoodAllergies() : p.getFoodAllergies();

        return new IpAdmissionResponse(
            a.getId(),
            a.getIpid(),
            p.getId(),
            a.getOpid(),
            a.getPmrn(),
            a.getAdmitDateTime(),
            a.getDischargeDateTime(),
            a.getStatus(),
            a.getUnitName(),
            a.getSpecialization(),
            a.getSubDepartment(),
            a.getDoctor(),
            a.getPatientType(),
            a.getAdmissionType(),
            a.getFeeType(),
            a.getBedType(),
            a.getWardName(),
            a.getBedNumber(),
            p.getTitle(),
            p.getFirstName(),
            p.getMiddleName(),
            p.getLastName(),
            fullName,
            p.getAge(),
            p.getGender(),
            a.getHusbandName(),
            a.getFatherName(),
            a.getNextOfKin(),
            a.getNationality(),
            a.getHeightCm(),
            a.getWeightKg(),
            a.getMaritalStatus(),
            a.getAadharNumber() != null ? a.getAadharNumber() : p.getAadharNumber(),
            a.getAbhaId() != null ? a.getAbhaId() : p.getAbhaId(),
            a.getMlc() != null ? a.getMlc() : Boolean.TRUE.equals(p.getMlc()),
            a.getMlcNumber() != null ? a.getMlcNumber() : p.getMlcNumber(),
            a.getMobileNumber(),
            a.getEmergencyContact(),
            a.getAddress(),
            a.getArea(),
            a.getCity(),
            a.getState(),
            a.getCountry(),
            a.getRemarks(),
            a.getDataSource() != null ? a.getDataSource() : "ACTUAL",
            a.getCreatedAt(),
            drugAllergies,
            foodAllergies,
            a.getFallRiskLevel() != null ? a.getFallRiskLevel() : "LOW",
            a.getIsolationPrecautions() != null ? a.getIsolationPrecautions() : "NONE",
            a.getCodeStatus() != null ? a.getCodeStatus() : "FULL"
        );
    }
}
