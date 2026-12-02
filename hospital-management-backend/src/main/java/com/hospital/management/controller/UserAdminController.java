package com.hospital.management.controller;

import com.hospital.management.dto.AuthUserResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RoleResponse;
import com.hospital.management.dto.UserUpsertRequest;
import com.hospital.management.entity.AppLoginAudit;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasAuthority('ADMIN_USERS')")
public class UserAdminController {
    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public LabPageResponse<AuthUserResponse> listUsers(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Long roleId,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listUsers(search, roleId, active, page, size);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthUserResponse createUser(@Valid @RequestBody UserUpsertRequest request) {
        return service.createUser(request);
    }

    @PutMapping("/users/{id}")
    public AuthUserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserUpsertRequest request) {
        return service.updateUser(id, request);
    }

    @PatchMapping("/users/{id}/status")
    public AuthUserResponse toggleUserStatus(@PathVariable Long id) {
        return service.toggleUserStatus(id);
    }

    @PostMapping("/users/{id}/unlock")
    public AuthUserResponse unlockUser(@PathVariable Long id) {
        return service.unlockUser(id);
    }

    @PostMapping("/users/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        service.resetUserPassword(id, body.get("newPassword"));
        return Map.of("message", "Password reset successfully");
    }

    @GetMapping("/roles")
    public List<RoleResponse> listRoles() {
        return service.listRoles();
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse createRole(@RequestBody CreateRolePayload body) {
        return service.createRole(body.code(), body.name(), body.description(), body.permissionCodes());
    }

    @PutMapping("/roles/{id}/permissions")
    public RoleResponse updateRolePermissions(@PathVariable Long id, @RequestBody Map<String, List<String>> body) {
        return service.updateRolePermissions(id, body.get("permissionCodes"));
    }

    @PatchMapping("/roles/{id}/status")
    public RoleResponse toggleRoleStatus(@PathVariable Long id) {
        return service.toggleRoleStatus(id);
    }

    @GetMapping("/permissions")
    public List<AppPermission> listPermissions() {
        return service.listPermissions();
    }

    @GetMapping("/login-audits")
    public LabPageResponse<AppLoginAudit> listLoginAudits(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listLoginAudits(search, status, page, size);
    }

    public record CreateRolePayload(String code, String name, String description, List<String> permissionCodes) {}
}
