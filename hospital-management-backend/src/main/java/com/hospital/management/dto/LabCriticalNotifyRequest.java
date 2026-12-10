package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabCriticalNotifyRequest(
    @NotBlank(message = "Notified clinician or recipient is required")
    @Size(max = 200)
    String notifiedTo,
    @Size(max = 400)
    String note,
    @Size(max = 80)
    String notifiedBy
) {}
