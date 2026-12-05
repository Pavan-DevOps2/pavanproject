package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record IpDietOrderRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    @NotBlank(message = "Diet type is required")
    String dietType,
    Boolean npo,
    String allergiesAndRestrictions,
    Integer caloriesTarget,
    String orderedBy,
    LocalDateTime startDateTime,
    String instructions
) {}
