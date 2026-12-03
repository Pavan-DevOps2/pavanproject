package com.hospital.management.dto;

import com.hospital.management.entity.LabSampleType;
import java.time.LocalDateTime;

public record LabSampleTypeResponse(
    Long id,
    String sampleCode,
    String sampleName,
    String containerName,
    String description,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static LabSampleTypeResponse from(LabSampleType entity) {
        return new LabSampleTypeResponse(
            entity.getId(),
            entity.getSampleCode(),
            entity.getSampleName(),
            entity.getContainerName(),
            entity.getDescription(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
