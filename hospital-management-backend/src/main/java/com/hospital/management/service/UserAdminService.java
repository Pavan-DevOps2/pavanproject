package com.hospital.management.service;

import com.hospital.management.dto.AuthUserResponse;
import com.hospital.management.dto.LabPageResponse;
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
import com.hospital.management.security.AuthPrincipalCache;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserAdminService {
    private final AppUserRepository userRepository;
    private final AppRoleRepository roleRepository;
    private final AppPermissionRepository permissionRepository;
    private final AppLoginAuditRepository auditRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired(required = false)
    private AuthPrincipalCache principalCache;

    public UserAdminService(
        AppUserRepository userRepository,
        AppRoleRepository roleRepository,
        AppPermissionRepository permissionRepository,
        AppLoginAuditRepository auditRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.auditRepository = auditRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<AuthUserResponse> listUsers(
        String search,
        Long roleId,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.max(1, Math.min(size, 100)),
            Sort.by(Sort.Direction.ASC, "username")
        );
        Page<AppUser> result = userRepository.search(trimToNull(search), roleId, active, pageable);
        return LabPageResponse.from(result, AuthUserResponse::from);
    }

    @Transactional
    public AuthUserResponse createUser(UserUpsertRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists: " + username);
        }
        String empCode = trimToNull(request.employeeCode());
        if (empCode != null && userRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee code already exists: " + empCode);
        }
        String email = trimToNull(request.email());
        if (email != null && userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists: " + email);
        }
        if (request.password() == null || request.password().trim().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        AppRole role = roleRepository.findById(request.roleId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));

        AppUser user = new AppUser();
        user.setEmployeeCode(empCode);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password().trim()));
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setMobileNumber(trimToNull(request.mobileNumber()));
        user.setDesignation(trimToNull(request.designation()));
        user.setDepartment(trimToNull(request.department()));
        user.setRole(role);
        user.setActive(request.active() == null || Boolean.TRUE.equals(request.active()));
        user.setLocked(Boolean.TRUE.equals(request.locked()));
        user.setMustChangePassword(Boolean.TRUE.equals(request.mustChangePassword()));
        return AuthUserResponse.from(userRepository.save(user));
    }

    @Transactional
    public AuthUserResponse updateUser(Long id, UserUpsertRequest request) {
        AppUser user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String empCode = trimToNull(request.employeeCode());
        if (empCode != null && userRepository.existsByEmployeeCodeIgnoreCaseAndIdNot(empCode, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee code already exists: " + empCode);
        }
        String email = trimToNull(request.email());
        if (email != null && userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists: " + email);
        }
        AppRole role = roleRepository.findById(request.roleId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));

        if (Boolean.FALSE.equals(request.active()) && user.getUsername().equalsIgnoreCase(SecurityUtils.currentUsernameOrSystem())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own active account");
        }

        user.setEmployeeCode(empCode);
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setMobileNumber(trimToNull(request.mobileNumber()));
        user.setDesignation(trimToNull(request.designation()));
        user.setDepartment(trimToNull(request.department()));
        user.setRole(role);
        if (request.active() != null) user.setActive(request.active());
        if (request.locked() != null) {
            user.setLocked(request.locked());
            if (!request.locked()) user.setFailedAttempts(0);
        }
        if (request.mustChangePassword() != null) user.setMustChangePassword(request.mustChangePassword());
        AuthUserResponse saved = AuthUserResponse.from(userRepository.save(user));
        if (principalCache != null) principalCache.evict(id);
        return saved;
    }

    @Transactional
    public AuthUserResponse toggleUserStatus(Long id) {
        AppUser user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.isActive() && user.getUsername().equalsIgnoreCase(SecurityUtils.currentUsernameOrSystem())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own active account");
        }
        user.setActive(!user.isActive());
        AuthUserResponse saved = AuthUserResponse.from(userRepository.save(user));
        if (principalCache != null) principalCache.evict(id);
        return saved;
    }

    @Transactional
    public AuthUserResponse unlockUser(Long id) {
        AppUser user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setLocked(false);
        user.setFailedAttempts(0);
        AuthUserResponse saved = AuthUserResponse.from(userRepository.save(user));
        if (principalCache != null) principalCache.evict(id);
        return saved;
    }

    @Transactional
    public void resetUserPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        AppUser user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        user.setLocked(false);
        user.setFailedAttempts(0);
        user.setMustChangePassword(true);
        userRepository.save(user);
        if (principalCache != null) principalCache.evict(id);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAllByOrderByIdAsc().stream()
            .map(RoleResponse::from)
            .toList();
    }

    @Transactional
    public RoleResponse createRole(String code, String name, String description, List<String> permissionCodes) {
        String normCode = code.trim().toUpperCase().replace(' ', '_');
        if (roleRepository.existsByCodeIgnoreCase(normCode)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role code already exists: " + normCode);
        }
        AppRole role = new AppRole();
        role.setCode(normCode);
        role.setName(name.trim());
        role.setDescription(trimToNull(description));
        role.setActive(true);
        role.setPermissions(resolvePermissions(permissionCodes));
        return RoleResponse.from(roleRepository.save(role));
    }

    @Transactional
    public RoleResponse updateRolePermissions(Long roleId, List<String> permissionCodes) {
        AppRole role = roleRepository.findById(roleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
        role.setPermissions(resolvePermissions(permissionCodes));
        RoleResponse saved = RoleResponse.from(roleRepository.save(role));
        if (principalCache != null) principalCache.evictAll();
        return saved;
    }

    @Transactional
    public RoleResponse toggleRoleStatus(Long roleId) {
        AppRole role = roleRepository.findById(roleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
        if ("ADMIN".equalsIgnoreCase(role.getCode()) && role.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Built-in ADMIN role cannot be deactivated");
        }
        String currentUsername = SecurityUtils.currentUsernameOrSystem();
        AppUser currentUser = userRepository.findByUsernameIgnoreCase(currentUsername).orElse(null);
        if (role.isActive() && currentUser != null && currentUser.getRole() != null
            && roleId.equals(currentUser.getRole().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own active role");
        }
        role.setActive(!role.isActive());
        RoleResponse saved = RoleResponse.from(roleRepository.save(role));
        if (principalCache != null) principalCache.evictAll();
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AppPermission> listPermissions() {
        return permissionRepository.findAllByOrderByModuleAscCodeAsc();
    }

    @Transactional(readOnly = true)
    public LabPageResponse<AppLoginAudit> listLoginAudits(String search, String status, int page, int size) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.max(1, Math.min(size, 100))
        );
        return LabPageResponse.from(
            auditRepository.search(trimToNull(search), trimToNull(status), pageable),
            a -> a
        );
    }

    private Set<AppPermission> resolvePermissions(List<String> codes) {
        Set<AppPermission> set = new HashSet<>();
        if (codes == null) return set;
        for (String code : codes) {
            if (code == null || code.isBlank()) continue;
            AppPermission p = permissionRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Permission not found: " + code));
            set.add(p);
        }
        return set;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
