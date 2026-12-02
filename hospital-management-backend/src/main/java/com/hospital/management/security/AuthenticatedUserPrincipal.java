package com.hospital.management.security;

import java.util.List;

public record AuthenticatedUserPrincipal(
    Long userId,
    String username,
    String fullName,
    String roleCode,
    String roleName,
    List<String> permissions
) {}
