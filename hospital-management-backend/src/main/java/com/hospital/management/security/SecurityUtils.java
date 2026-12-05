package com.hospital.management.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static String currentUsernameOrSystem() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "SYSTEM";
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof AuthenticatedUserPrincipal user) {
            return user.username();
        }
        String name = auth.getName();
        return (name == null || name.isBlank()) ? "SYSTEM" : name;
    }

    public static String currentDisplayNameOrUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof AuthenticatedUserPrincipal user && user.fullName() != null && !user.fullName().isBlank()) {
            return user.fullName();
        }
        return auth.getName();
    }

    public static String resolveReportSource(String requestedSource) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return requestedSource;
        }
        boolean canSelectSource = auth.getAuthorities().stream()
            .anyMatch(a -> "REPORT_PATIENT_SOURCE".equals(a.getAuthority()));
        return canSelectSource ? requestedSource : "ALL";
    }
}
