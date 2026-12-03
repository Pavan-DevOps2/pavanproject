package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LabTestReportMappingRequest(
    @NotNull(message = "Test is required")
    Long testId,

    @NotNull(message = "Report template is required")
    Long templateId,

    Boolean defaultMapping,

    Boolean active,

    @Valid
    List<LabReportParameterMappingItem> parameterMappings
) {}
