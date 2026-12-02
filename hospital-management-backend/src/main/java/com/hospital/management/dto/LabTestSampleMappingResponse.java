package com.hospital.management.dto;

import com.hospital.management.entity.LabTestSampleMapping;
import java.time.LocalDateTime;

public record LabTestSampleMappingResponse(
    Long id,
    Long testId,
    String testCode,
    String testName,
    Long departmentId,
    String departmentName,
    Long sampleTypeId,
    String sampleCode,
    String sampleName,
    String containerName,
    boolean defaultSample,
    boolean active,
    LocalDateTime updatedAt
) {
    public static LabTestSampleMappingResponse from(LabTestSampleMapping entity) {
        return new LabTestSampleMappingResponse(
            entity.getId(),
            entity.getTest().getId(),
            entity.getTest().getTestCode(),
            entity.getTest().getTestName(),
            entity.getTest().getDepartment().getId(),
            entity.getTest().getDepartment().getName(),
            entity.getSampleType().getId(),
            entity.getSampleType().getSampleCode(),
            entity.getSampleType().getSampleName(),
            entity.getSampleType().getContainerName(),
            entity.isDefaultSample(),
            entity.isActive(),
            entity.getUpdatedAt()
        );
    }
}
