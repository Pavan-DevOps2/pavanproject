package com.hospital.management.dto;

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
    String city,
    String state,
    String country,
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
            p.getMobileNumber(),
            c.getPatientType(),
            c.getSpecialization(),
            c.getDoctor(),
            c.getUnitName(),
            c.getFeeType(),
            c.getConsultationFee(),
            c.getCharity(),
            c.getNetAmount(),
            c.getCaseType(),
            p.getAddress(),
            p.getCity(),
            p.getState(),
            p.getCountry(),
            c.getCreatedAt()
        );
    }
}
