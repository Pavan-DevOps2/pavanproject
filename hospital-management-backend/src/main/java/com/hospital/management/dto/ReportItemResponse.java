package com.hospital.management.dto;

import com.hospital.management.entity.Address;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record ReportItemResponse(
    Long consultationId,
    Long patientId,
    String pmrn,
    String opid,
    String registrationType,
    String dataSource,
    LocalDate registrationDate,
    String patientName,
    Integer age,
    String ageUnit,
    String gender,
    LocalDate dateOfBirth,
    String mobileNumber,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    BigDecimal consultationFee,
    BigDecimal charity,
    BigDecimal netAmount,
    String caseType,
    String address,
    String locality,
    String village,
    String mandal,
    String district,
    String city,
    String state,
    String country,
    String pin,
    String aadharNumber,
    String abhaId,
    String maritalStatus,
    boolean mlc,
    String mlcNumber,
    LocalDateTime createdAt
) {
    public static ReportItemResponse from(OpConsultation c) {
        Patient p = c.getPatient();
        String fullName = Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));

        String regType = c.getRegistrationType();
        if (regType == null) {
            regType = c.getOpid() != null && c.getOpid().equals(p.getOpid()) ? "NEW" : "OLD";
        }
        String source = c.getDataSource() != null
            ? c.getDataSource()
            : (p.getDataSource() != null ? p.getDataSource() : "ACTUAL");

        Address addr = p.getAddressRecord();
        String locality = addr != null && addr.getLocality() != null ? addr.getLocality() : p.getArea();
        String village = addr != null ? addr.getVillage() : null;
        String mandal = addr != null ? addr.getMandal() : null;
        String district = addr != null && addr.getDistrict() != null ? addr.getDistrict() : p.getCity();
        String state = addr != null && addr.getState() != null ? addr.getState() : p.getState();
        String country = addr != null && addr.getCountry() != null ? addr.getCountry() : p.getCountry();
        String pin = addr != null ? addr.getPin() : null;
        String mobile = addr != null && addr.getMobileNumber() != null ? addr.getMobileNumber() : p.getMobileNumber();

        return new ReportItemResponse(
            c.getId(),
            p.getId(),
            p.getPmrn(),
            c.getOpid(),
            regType,
            source,
            c.getRegistrationDate(),
            fullName,
            p.getAge(),
            p.getAgeUnit() != null ? p.getAgeUnit() : "Y",
            p.getGender(),
            p.getDateOfBirth(),
            mobile,
            c.getPatientType(),
            c.getSpecialization(),
            c.getDoctor(),
            c.getUnitName(),
            c.getFeeType(),
            c.getConsultationFee(),
            c.getCharity(),
            c.getNetAmount(),
            c.getCaseType(),
            addr != null && addr.getAddressLine() != null ? addr.getAddressLine() : p.getAddress(),
            locality,
            village,
            mandal,
            district,
            p.getCity(),
            state,
            country,
            pin,
            p.getAadharNumber(),
            p.getAbhaId(),
            p.getMaritalStatus(),
            Boolean.TRUE.equals(p.getMlc()),
            p.getMlcNumber(),
            c.getCreatedAt()
        );
    }
}
