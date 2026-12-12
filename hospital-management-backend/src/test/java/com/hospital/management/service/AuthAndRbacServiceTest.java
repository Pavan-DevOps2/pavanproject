package com.hospital.management.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.dto.ChangePasswordRequest;
import com.hospital.management.dto.LoginRequest;
import com.hospital.management.dto.LoginResponse;
import com.hospital.management.dto.RoleResponse;
import com.hospital.management.dto.UserUpsertRequest;
import com.hospital.management.entity.AppLoginAudit;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppLoginAuditRepository;
import com.hospital.management.repository.AppPermissionRepository;
import com.hospital.management.repository.AppRoleRepository;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.AuthenticatedUserPrincipal;
import com.hospital.management.security.JwtService;
import org.springframework.mock.env.MockEnvironment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthAndRbacServiceTest {

    @Mock private AppUserRepository userRepository;
    @Mock private AppLoginAuditRepository auditRepository;
    @Mock private AppRoleRepository roleRepository;
    @Mock private AppPermissionRepository permissionRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;
    private UserAdminService userAdminService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void jwtServiceRejectsSigningKeysShorterThan32Bytes() {
        assertThrows(IllegalArgumentException.class, () ->
            new JwtService("too-short", 3600000L, new ObjectMapper())
        );
    }

    @Test
    void demoUsersAreNotSeededUnlessExplicitlyEnabled() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("local-demo");
        AuthSeedService seedService = new AuthSeedService(
            permissionRepository,
            roleRepository,
            userRepository,
            passwordEncoder,
            environment
        );

        seedService.seedAuthDefaults();

        verifyNoInteractions(userRepository);
    }

    @Test
    void localDemoProfileSeedsUsersThatMustChangeTheirPasswords() {
        when(permissionRepository.findByCodeIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(permissionRepository.save(any(AppPermission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(roleRepository.findByCodeIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(roleRepository.save(any(AppRole.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByEmployeeCodeIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("local-demo");
        environment.setProperty("app.auth.seed-demo-users", "true");
        AuthSeedService seedService = new AuthSeedService(
            permissionRepository,
            roleRepository,
            userRepository,
            passwordEncoder,
            environment
        );

        seedService.seedAuthDefaults();

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository, times(15)).save(userCaptor.capture());
        assertTrue(userCaptor.getAllValues().stream().allMatch(AppUser::isMustChangePassword));
    }

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(
            "TestJwtSigningSecretKeyForCarePointHmsUnitTestsAtLeast64BytesLong!",
            3600000L,
            new ObjectMapper()
        );
        authService = new AuthService(userRepository, auditRepository, passwordEncoder, jwtService);
        userAdminService = new UserAdminService(
            userRepository, roleRepository, permissionRepository, auditRepository, passwordEncoder
        );
    }

    @Test
    void loginIssuesValidJwtAndLocksAfterFiveFailedAttempts() {
        AppPermission perm = new AppPermission();
        perm.setCode("LAB_VERIFY");
        perm.setModule("LAB");
        perm.setName("Verify Lab");
        perm.setActive(true);

        AppRole role = new AppRole();
        role.setId(1L);
        role.setCode("PATHOLOGIST");
        role.setName("Consultant Pathologist");
        role.setActive(true);
        role.setPermissions(Set.of(perm));

        AppUser user = new AppUser();
        user.setId(7L);
        user.setUsername("patho1");
        user.setPasswordHash(passwordEncoder.encode("Secret@123"));
        user.setFullName("Dr. Meera");
        user.setRole(role);
        user.setActive(true);

        when(userRepository.findByUsernameIgnoreCase("patho1")).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoginResponse ok = authService.login(new LoginRequest("patho1", "Secret@123"), "127.0.0.1", "JUnit");
        assertNotNull(ok.token());
        assertEquals("PATHOLOGIST", ok.user().roleCode());

        AuthenticatedUserPrincipal parsed = jwtService.parseAndValidate(ok.token());
        assertNotNull(parsed);
        assertEquals("patho1", parsed.username());
        assertEquals(7L, parsed.userId());
        assertTrue(parsed.permissions().contains("LAB_VERIFY"));
        assertNull(jwtService.parseAndValidate(ok.token() + "tamper"));

        for (int i = 0; i < 4; i++) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                authService.login(new LoginRequest("patho1", "wrong"), "127.0.0.1", "JUnit")
            );
            assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
            assertFalse(user.isLocked());
        }

        ResponseStatusException lockEx = assertThrows(ResponseStatusException.class, () ->
            authService.login(new LoginRequest("patho1", "wrong"), "127.0.0.1", "JUnit")
        );
        assertEquals(HttpStatus.UNAUTHORIZED, lockEx.getStatusCode());
        assertTrue(user.isLocked());

        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        userAdminService.unlockUser(7L);
        assertFalse(user.isLocked());
        assertEquals(0, user.getFailedAttempts());
    }

    @Test
    void createUserRejectsDuplicateUsername() {
        when(userRepository.existsByUsernameIgnoreCase("admin")).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            userAdminService.createUser(new UserUpsertRequest(
                null, "admin", "Pass@123", "Dup Admin", null, null, null, null, 1L, true, false, false
            ))
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void disabledUserLoginAuditChangePasswordAndRoleManagement() {
        AppRole customRole = new AppRole();
        customRole.setId(5L);
        customRole.setCode("DOCTOR");
        customRole.setName("Consultant Doctor");
        customRole.setActive(true);

        AppUser user = new AppUser();
        user.setId(15L);
        user.setUsername("doctor1");
        user.setPasswordHash(passwordEncoder.encode("OldPass@123"));
        user.setFullName("Dr. Arjun");
        user.setRole(customRole);
        user.setActive(false);

        when(userRepository.findByUsernameIgnoreCase("doctor1")).thenReturn(Optional.of(user));
        ResponseStatusException disabledEx = assertThrows(ResponseStatusException.class, () ->
            authService.login(new LoginRequest("doctor1", "OldPass@123"), "10.0.0.5", "Chrome")
        );
        assertEquals(HttpStatus.FORBIDDEN, disabledEx.getStatusCode());

        ArgumentCaptor<AppLoginAudit> auditCaptor = ArgumentCaptor.forClass(AppLoginAudit.class);
        verify(auditRepository).save(auditCaptor.capture());
        assertEquals("DISABLED", auditCaptor.getValue().getStatus());
        assertEquals("10.0.0.5", auditCaptor.getValue().getIpAddress());

        // Reset password marks mustChangePassword = true
        when(userRepository.findById(15L)).thenReturn(Optional.of(user));
        user.setLocked(true);
        user.setFailedAttempts(5);
        userAdminService.resetUserPassword(15L, "Temp@999");
        assertFalse(user.isLocked());
        assertEquals(0, user.getFailedAttempts());
        assertTrue(user.isMustChangePassword());
        assertTrue(passwordEncoder.matches("Temp@999", user.getPasswordHash()));

        // Authenticated change password clears mustChangePassword
        AuthenticatedUserPrincipal principal = new AuthenticatedUserPrincipal(
            15L, "doctor1", "Dr. Arjun", "DOCTOR", "Consultant Doctor", List.of("OP_VIEW")
        );
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("OP_VIEW"))
            )
        );

        assertThrows(ResponseStatusException.class, () ->
            authService.changePassword(new ChangePasswordRequest("WrongTemp", "NewPass@123"))
        );

        authService.changePassword(new ChangePasswordRequest("Temp@999", "NewPass@123"));
        assertFalse(user.isMustChangePassword());
        assertTrue(passwordEncoder.matches("NewPass@123", user.getPasswordHash()));

        // Role creation, permission mapping, and built-in ADMIN protection
        AppPermission perm = new AppPermission();
        perm.setCode("OP_VIEW");
        perm.setModule("OP");
        perm.setName("OP View");
        when(roleRepository.existsByCodeIgnoreCase("WARD_NURSE")).thenReturn(false);
        when(permissionRepository.findByCodeIgnoreCase("OP_VIEW")).thenReturn(Optional.of(perm));
        when(roleRepository.save(any(AppRole.class))).thenAnswer(inv -> {
            AppRole r = inv.getArgument(0);
            if (r.getId() == null) r.setId(99L);
            return r;
        });

        RoleResponse createdRole = userAdminService.createRole("ward nurse", "Ward Nurse", "Nurse", List.of("OP_VIEW"));
        assertEquals("WARD_NURSE", createdRole.code());
        assertTrue(createdRole.permissionCodes().contains("OP_VIEW"));

        AppRole adminRole = new AppRole();
        adminRole.setId(1L);
        adminRole.setCode("ADMIN");
        adminRole.setActive(true);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(adminRole));
        ResponseStatusException adminEx = assertThrows(ResponseStatusException.class, () ->
            userAdminService.toggleRoleStatus(1L)
        );
        assertEquals(HttpStatus.BAD_REQUEST, adminEx.getStatusCode());

        // Sliding refreshSession rejects disabled user, then issues fresh token once active
        when(userRepository.findByUsernameIgnoreCase("doctor1")).thenReturn(Optional.of(user));
        ResponseStatusException inactiveRefresh = assertThrows(ResponseStatusException.class, () ->
            authService.refreshSession()
        );
        assertEquals(HttpStatus.FORBIDDEN, inactiveRefresh.getStatusCode());

        user.setActive(true);
        LoginResponse refreshed = authService.refreshSession();
        assertNotNull(refreshed.token());
        assertEquals("doctor1", refreshed.user().username());
    }
}
