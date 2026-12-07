package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record IpRoundRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    LocalDateTime roundDateTime,
    String roundType,
    String doctorName,
    String severityFlag,
    String subjectiveFindings,
    String objectiveFindings,
    String assessment,
    @NotBlank(message = "Plan & advice is required")
    String planAndAdvice,
    String medications
) {}
