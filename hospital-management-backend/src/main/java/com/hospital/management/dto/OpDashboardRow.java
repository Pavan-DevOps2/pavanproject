package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OpDashboardRow(
    Long consultationId,
    Long patientId,
    String opid,
    String patientOpid,
    String registrationType,
    String dataSource,
    LocalDate registrationDate,
    String gender,
    Integer age,
    String ageUnit,
    String abhaId,
    String aadharNumber,
    Boolean mlc,
    String patientType,
    String specialization,
    String doctor,
    String unitName,
    String feeType,
    BigDecimal consultationFee,
    BigDecimal charity,
    BigDecimal netAmount,
    String caseType,
    String createdBy,
    String addrDistrict,
    String patientCity,
    String addrMandal,
    String addrVillage
) {}
