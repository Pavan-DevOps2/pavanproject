package com.hospital.management.controller;

import com.hospital.management.dto.AuthUserResponse;
import com.hospital.management.dto.ChangePasswordRequest;
import com.hospital.management.dto.LoginRequest;
import com.hospital.management.dto.LoginResponse;
import com.hospital.management.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = httpRequest.getRemoteAddr();
        }
        String ua = httpRequest.getHeader("User-Agent");
        return authService.login(request, ip, ua);
    }

    @GetMapping("/me")
    public AuthUserResponse me() {
        return authService.getCurrentUser();
    }

    @PostMapping("/refresh")
    public LoginResponse refresh() {
        return authService.refreshSession();
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Map.of("message", "Password updated successfully");
    }
}
