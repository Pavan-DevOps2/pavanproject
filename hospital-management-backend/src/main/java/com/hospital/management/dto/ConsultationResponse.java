package com.hospital.management.dto;

import com.hospital.management.entity.OpConsultation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ConsultationResponse(
    Long id,
    String opid,
    String pmrn,
    Long patientId,
    String registrationType,
    String dataSource,
    LocalDate registrationDate,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    BigDecimal consultationFee,
    BigDecimal charity,
    BigDecimal netAmount,
    String caseType,
    LocalDateTime createdAt
) {
    public static ConsultationResponse from(OpConsultation c) {
        String regType = c.getRegistrationType();
        if (regType == null) {
            regType = c.getOpid() != null && c.getOpid().equals(c.getPatient().getOpid()) ? "NEW" : "OLD";
        }
        String source = c.getDataSource() != null ? c.getDataSource() : "ACTUAL";
        return new ConsultationResponse(
            c.getId(),
            c.getOpid(),
            c.getPatient().getPmrn(),
            c.getPatient().getId(),
            regType,
            source,
            c.getRegistrationDate(),
            c.getPatientType(),
            c.getSpecialization(),
            c.getDoctor(),
            c.getUnitName(),
            c.getFeeType(),
            c.getConsultationFee(),
            c.getCharity(),
            c.getNetAmount(),
            c.getCaseType(),
            c.getCreatedAt()
        );
    }
}
