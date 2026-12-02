package com.hospital.management.dto;

import com.hospital.management.entity.LabTestParameter;
import java.time.LocalDateTime;

public record LabTestParameterResponse(
    Long id,
    Long testId,
    String testCode,
    String testName,
    String parameterCode,
    String parameterName,
    String groupHeader,
    String unit,
    String dataType,
    String allowedOptions,
    Integer decimalPlaces,
    Integer displayOrder,
    boolean required,
    boolean active,
    LocalDateTime updatedAt
) {
    public static LabTestParameterResponse from(LabTestParameter entity) {
        return new LabTestParameterResponse(
            entity.getId(),
            entity.getTest().getId(),
            entity.getTest().getTestCode(),
            entity.getTest().getTestName(),
            entity.getParameterCode(),
            entity.getParameterName(),
            entity.getGroupHeader(),
            entity.getUnit(),
            entity.getDataType(),
            entity.getAllowedOptions(),
            entity.getDecimalPlaces(),
            entity.getDisplayOrder(),
            entity.isRequired(),
            entity.isActive(),
            entity.getUpdatedAt()
        );
    }
}
