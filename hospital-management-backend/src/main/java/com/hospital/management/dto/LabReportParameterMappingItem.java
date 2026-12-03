package com.hospital.management.dto;

import com.hospital.management.entity.LabReportParameterMapping;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LabReportParameterMappingItem(
    @NotNull(message = "Parameter ID is required")
    Long parameterId,

    String parameterCode,
    String parameterName,
    String unit,
    String dataType,

    @Min(value = 1, message = "Display order must be at least 1")
    Integer displayOrder,

    Boolean visible,

    @Size(max = 140, message = "Custom label must be at most 140 characters")
    String customLabel
) {
    public static LabReportParameterMappingItem from(LabReportParameterMapping entity) {
        return new LabReportParameterMappingItem(
            entity.getParameter().getId(),
            entity.getParameter().getParameterCode(),
            entity.getParameter().getParameterName(),
            entity.getParameter().getUnit(),
            entity.getParameter().getDataType(),
            entity.getDisplayOrder(),
            entity.isVisible(),
            entity.getCustomLabel()
        );
    }
}
