package com.hospital.management.dto;

import com.hospital.management.entity.LabDepartment;
import java.time.LocalDateTime;

public record LabDepartmentResponse(
    Long id,
    String code,
    String name,
    String description,
    Integer displayOrder,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static LabDepartmentResponse from(LabDepartment entity) {
        return new LabDepartmentResponse(
            entity.getId(),
            entity.getCode(),
            entity.getName(),
            entity.getDescription(),
            entity.getDisplayOrder(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
