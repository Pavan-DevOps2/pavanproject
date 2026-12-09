package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabRejectSampleRequest(
    @NotBlank(message = "Rejection reason is required")
    @Size(max = 300)
    String reason,
    @Size(max = 80)
    String rejectedBy
) {}
