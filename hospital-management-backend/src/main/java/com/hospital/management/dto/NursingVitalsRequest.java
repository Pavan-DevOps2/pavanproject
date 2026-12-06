package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NursingVitalsRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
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
    String notes
) {}
