package com.hospital.management.dto;

import jakarta.validation.constraints.NotNull;

public record LabTestSampleMappingRequest(
    @NotNull(message = "Test is required")
    Long testId,

    @NotNull(message = "Sample type is required")
    Long sampleTypeId,

    Boolean defaultSample,

    Boolean active
) {}
