package com.hospital.management.dto;

import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import java.util.List;

public record RoleResponse(
    Long id,
    String code,
    String name,
    String description,
    boolean active,
    List<String> permissionCodes
) {
    public static RoleResponse from(AppRole r) {
        return new RoleResponse(
            r.getId(),
            r.getCode(),
            r.getName(),
            r.getDescription(),
            r.isActive(),
            r.getPermissions().stream()
                .filter(AppPermission::isActive)
                .map(AppPermission::getCode)
                .sorted()
                .toList()
        );
    }
}
