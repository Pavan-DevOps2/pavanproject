package com.hospital.management.dto;

import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppUser;
import java.time.LocalDateTime;
import java.util.List;

public record AuthUserResponse(
    Long id,
    String employeeCode,
    String username,
    String fullName,
    String email,
    String mobileNumber,
    String designation,
    String department,
    Long roleId,
    String roleCode,
    String roleName,
    List<String> permissions,
    boolean active,
    boolean locked,
    int failedAttempts,
    boolean mustChangePassword,
    LocalDateTime lastLoginAt
) {
    public static AuthUserResponse from(AppUser u) {
        List<String> perms = u.getRole().getPermissions().stream()
            .filter(AppPermission::isActive)
            .map(AppPermission::getCode)
            .sorted()
            .toList();
        return new AuthUserResponse(
            u.getId(),
            u.getEmployeeCode(),
            u.getUsername(),
            u.getFullName(),
            u.getEmail(),
            u.getMobileNumber(),
            u.getDesignation(),
            u.getDepartment(),
            u.getRole().getId(),
            u.getRole().getCode(),
            u.getRole().getName(),
            perms,
            u.isActive(),
            u.isLocked(),
            u.getFailedAttempts(),
            u.isMustChangePassword(),
            u.getLastLoginAt()
        );
    }
}
