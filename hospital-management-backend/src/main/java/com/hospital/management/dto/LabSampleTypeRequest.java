package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabSampleTypeRequest(
    @NotBlank(message = "Sample code is required")
    @Size(max = 32, message = "Sample code must be at most 32 characters")
    String sampleCode,

    @NotBlank(message = "Sample name is required")
    @Size(max = 120, message = "Sample name must be at most 120 characters")
    String sampleName,

    @Size(max = 120, message = "Container name must be at most 120 characters")
    String containerName,

    @Size(max = 500, message = "Description must be at most 500 characters")
    String description,

    Boolean active
) {}
