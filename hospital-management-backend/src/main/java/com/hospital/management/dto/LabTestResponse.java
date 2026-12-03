package com.hospital.management.dto;

import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LabTestResponse(
    Long id,
    String testCode,
    String testName,
    Long departmentId,
    String departmentCode,
    String departmentName,
    String testCategory,
    String testType,
    Long defaultSampleTypeId,
    String defaultSampleCode,
    String defaultSampleName,
    Integer tatHours,
    BigDecimal testPrice,
    boolean outsourced,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static LabTestResponse from(LabTest entity) {
        LabSampleType sample = entity.getDefaultSampleType();
        return new LabTestResponse(
            entity.getId(),
            entity.getTestCode(),
            entity.getTestName(),
            entity.getDepartment().getId(),
            entity.getDepartment().getCode(),
            entity.getDepartment().getName(),
            entity.getTestCategory(),
            entity.getTestType(),
            sample != null ? sample.getId() : null,
            sample != null ? sample.getSampleCode() : null,
            sample != null ? sample.getSampleName() : null,
            entity.getTatHours(),
            entity.getTestPrice(),
            entity.isOutsourced(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
