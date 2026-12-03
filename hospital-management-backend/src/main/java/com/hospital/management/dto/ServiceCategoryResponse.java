package com.hospital.management.dto;

import com.hospital.management.entity.ServiceCategory;

public record ServiceCategoryResponse(
    Long id,
    String code,
    String name,
    String description,
    Integer displayOrder,
    boolean active
) {
    public static ServiceCategoryResponse from(ServiceCategory c) {
        return new ServiceCategoryResponse(
            c.getId(),
            c.getCode(),
            c.getName(),
            c.getDescription(),
            c.getDisplayOrder(),
            c.isActive()
        );
    }
}
