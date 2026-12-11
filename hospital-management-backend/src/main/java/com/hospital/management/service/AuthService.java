package com.hospital.management.service;

import com.hospital.management.dto.AuthUserResponse;
import com.hospital.management.dto.ChangePasswordRequest;
import com.hospital.management.dto.LoginRequest;
import com.hospital.management.dto.LoginResponse;
import com.hospital.management.entity.AppLoginAudit;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppLoginAuditRepository;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.AuthPrincipalCache;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class AuthService {
    private static final int MAX_FAILED_ATTEMPTS = 5;

    private final AppUserRepository userRepository;
    private final AppLoginAuditRepository auditRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Autowired(required = false)
    private AuthPrincipalCache principalCache;

    public AuthService(
        AppUserRepository userRepository,
        AppLoginAuditRepository auditRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.auditRepository = auditRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public LoginResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String username = request.username().trim();
        AppUser user = userRepository.findByUsernameIgnoreCase(username).orElse(null);
        if (user == null) {
            recordAudit(username, null, "BAD_CREDENTIALS", ipAddress, userAgent);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        if (!user.isActive() || user.getRole() == null || !user.getRole().isActive()) {
            recordAudit(user.getUsername(), user.getId(), "DISABLED", ipAddress, userAgent);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account or role is inactive. Contact administrator.");
        }
        if (user.isLocked()) {
            recordAudit(user.getUsername(), user.getId(), "LOCKED", ipAddress, userAgent);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is locked after repeated failed attempts. Contact administrator to unlock.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int nextAttempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(nextAttempts);
            if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
                user.setLocked(true);
            }
            userRepository.save(user);
            if (user.isLocked() && principalCache != null) {
                principalCache.evict(user.getId());
            }
            recordAudit(user.getUsername(), user.getId(), user.isLocked() ? "LOCKED" : "BAD_CREDENTIALS", ipAddress, userAgent);
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                user.isLocked()
                    ? "Account locked due to 5 failed login attempts. Contact administrator."
                    : "Invalid username or password"
            );
        }

        user.setFailedAttempts(0);
        user.setLastLoginAt(LocalDateTime.now());
        AppUser saved = userRepository.save(user);
        recordAudit(saved.getUsername(), saved.getId(), "SUCCESS", ipAddress, userAgent);

        String token = jwtService.generateToken(saved);
        return new LoginResponse(token, AuthUserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser() {
        String username = SecurityUtils.currentUsernameOrSystem();
        AppUser user = userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
        return AuthUserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse refreshSession() {
        String username = SecurityUtils.currentUsernameOrSystem();
        AppUser user = userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
        if (!user.isActive() || user.getRole() == null || !user.getRole().isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account or role is inactive.");
        }
        if (user.isLocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is locked.");
        }
        String token = jwtService.generateToken(user);
        return new LoginResponse(token, AuthUserResponse.from(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        String username = SecurityUtils.currentUsernameOrSystem();
        AppUser user = userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        if (principalCache != null) {
            principalCache.evict(user.getId());
        }
    }

    private void recordAudit(String username, Long userId, String status, String ipAddress, String userAgent) {
        AppLoginAudit audit = new AppLoginAudit();
        audit.setUsername(username.length() > 60 ? username.substring(0, 60) : username);
        audit.setUserId(userId);
        audit.setStatus(status);
        audit.setIpAddress(ipAddress != null && ipAddress.length() > 64 ? ipAddress.substring(0, 64) : ipAddress);
        audit.setUserAgent(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        audit.setEventTime(LocalDateTime.now());
        auditRepository.save(audit);
    }
}
