package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabOperationReportResponse;
import com.hospital.management.dto.LoginRequest;
import com.hospital.management.dto.LoginResponse;
import com.hospital.management.dto.AuthUserResponse;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.AuthService;
import com.hospital.management.service.BulkInvestigationService;
import com.hospital.management.service.LabOrderService;
import com.hospital.management.service.LabReportService;
import com.hospital.management.service.OpBillingService;
import com.hospital.management.service.PatientService;
import com.hospital.management.service.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
    HealthController.class,
    AuthController.class,
    UserAdminController.class,
    PatientController.class,
    LabOrderController.class,
    LabReportController.class,
    BulkInvestigationController.class,
    OpBillingController.class
})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
    "app.jwt.secret=TestJwtSigningSecretKeyForCarePointHmsWebMvcSecurityTests64Bytes!",
    "app.jwt.expiration-ms=3600000"
})
class SecurityRbacWebMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private AppUserRepository userRepository;
    @MockitoBean private AuthService authService;
    @MockitoBean private UserAdminService userAdminService;
    @MockitoBean private PatientService patientService;
    @MockitoBean private LabOrderService labOrderService;
    @MockitoBean private LabReportService labReportService;
    @MockitoBean private BulkInvestigationService bulkInvestigationService;
    @MockitoBean private OpBillingService opBillingService;

    private String issueTokenForUser(long id, String username, String roleCode, String... permCodes) {
        AppRole role = new AppRole();
        role.setId(id);
        role.setCode(roleCode);
        role.setName(roleCode);
        role.setActive(true);
        Set<AppPermission> perms = new java.util.HashSet<>();
        for (String pc : permCodes) {
            AppPermission p = new AppPermission();
            p.setCode(pc);
            p.setModule("MOD");
            p.setName(pc);
            p.setActive(true);
            perms.add(p);
        }
        role.setPermissions(perms);

        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(username);
        user.setFullName(username);
        user.setRole(role);
        user.setActive(true);
        user.setLocked(false);

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        return jwtService.generateToken(user);
    }

    @Test
    void enforcesAuthenticationAndRolePermissions() throws Exception {
        // Health is public
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk());

        // Unauthenticated protected route -> 401
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isUnauthorized());

        // LAB_TECH cannot verify lab reports or open admin users -> 403
        String labTechToken = issueTokenForUser(10L, "labtech", "LAB_TECH", "LAB_WORKBENCH", "LAB_REPORTS");
        mockMvc.perform(post("/api/lab/orders/tests/1/verify")
                .header("Authorization", "Bearer " + labTechToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"verifiedBy\":\"Tech\",\"pathologistNote\":\"\"}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + labTechToken))
            .andExpect(status().isForbidden());

        // BILLING_CLERK without BILLING_CANCEL cannot cancel OP bill -> 403
        String billingToken = issueTokenForUser(11L, "billing", "BILLING_CLERK", "BILLING_OP", "BILLING_IP");
        mockMvc.perform(post("/api/billing/op/bills/1/cancel")
                .header("Authorization", "Bearer " + billingToken))
            .andExpect(status().isForbidden());

        // ADMIN with ADMIN_USERS succeeds -> 200
        String adminToken = issueTokenForUser(1L, "admin", "ADMIN", "ADMIN_USERS", "LAB_VERIFY");
        when(userAdminService.listUsers(null, null, null, 0, 25))
            .thenReturn(new LabPageResponse<>(List.of(), 0, 25, 0, 0));
        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk());

        // PATHOLOGIST with LAB_VERIFY succeeds -> 200
        mockMvc.perform(post("/api/lab/orders/tests/1/verify")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"verifiedBy\":\"Dr. Meera\",\"pathologistNote\":\"OK\"}"))
            .andExpect(status().isOk());

        // Login is public; /api/auth/me requires JWT
        AuthUserResponse doctorDto = new AuthUserResponse(
            20L, "EMP-007", "doctor", "Dr. Arjun", null, null, "Physician", "General Medicine",
            5L, "DOCTOR", "Consultant Doctor", List.of("OP_VIEW", "IP_VIEW", "LAB_REPORTS"),
            true, false, 0, false, null
        );
        when(authService.login(any(LoginRequest.class), any(), any()))
            .thenReturn(new LoginResponse("sample-jwt", doctorDto));
        mockMvc.perform(post("/api/auth/login")
                .header("Origin", "https://carepoint-demo.trycloudflare.com")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"doctor\",\"password\":\"Doctor@123\"}"))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                .string("Access-Control-Allow-Origin", "https://carepoint-demo.trycloudflare.com"))
            .andExpect(jsonPath("$.token").value("sample-jwt"));

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        String doctorToken = issueTokenForUser(20L, "doctor", "DOCTOR", "OP_VIEW", "IP_VIEW", "LAB_REPORTS");
        when(authService.getCurrentUser()).thenReturn(doctorDto);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + doctorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.roleCode").value("DOCTOR"));

        // DOCTOR with OP_VIEW + LAB_REPORTS can search patients and view lab reports, but cannot register new OP or collect samples
        when(patientService.search("raju")).thenReturn(List.of());
        mockMvc.perform(get("/api/patients/search?query=raju")
                .header("Authorization", "Bearer " + doctorToken))
            .andExpect(status().isOk());

        when(labReportService.getLabReport(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        )).thenReturn(new LabOperationReportResponse(
            "OP", "labDepartment", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, List.of(), List.of()
        ));
        mockMvc.perform(get("/api/reports/lab?encounterType=OP")
                .header("Authorization", "Bearer " + doctorToken))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/patients")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/lab/orders/tests/1/collect")
                .header("Authorization", "Bearer " + doctorToken))
            .andExpect(status().isForbidden());

        // LAB_TECH can collect specimen but cannot run BULK_OPERATIONS
        mockMvc.perform(post("/api/lab/orders/tests/1/collect")
                .header("Authorization", "Bearer " + labTechToken))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/bulk-investigations/recent")
                .header("Authorization", "Bearer " + labTechToken))
            .andExpect(status().isForbidden());

        // BULK_OPERATIONS user succeeds on /api/bulk-investigations/recent
        String bulkToken = issueTokenForUser(30L, "bulkadmin", "ADMIN", "BULK_OPERATIONS");
        when(bulkInvestigationService.getRecentBulkOrders(any(), any(), anyInt(), anyInt()))
            .thenReturn(new LabPageResponse<>(List.of(), 0, 25, 0, 0));
        mockMvc.perform(get("/api/bulk-investigations/recent")
                .header("Authorization", "Bearer " + bulkToken))
            .andExpect(status().isOk());

        // Without REPORT_PATIENT_SOURCE, requested dataSource=SYSTEM is coerced to ALL
        mockMvc.perform(get("/api/reports/lab?encounterType=OP&dataSource=SYSTEM")
                .header("Authorization", "Bearer " + doctorToken))
            .andExpect(status().isOk());
        verify(labReportService, times(2)).getLabReport(
            eq("OP"), eq("ALL"), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        );

        // With REPORT_PATIENT_SOURCE, requested dataSource=SYSTEM is honored
        String sourceToken = issueTokenForUser(40L, "misuser", "MIS", "LAB_REPORTS", "REPORT_PATIENT_SOURCE");
        mockMvc.perform(get("/api/reports/lab?encounterType=OP&dataSource=SYSTEM")
                .header("Authorization", "Bearer " + sourceToken))
            .andExpect(status().isOk());
        verify(labReportService).getLabReport(
            eq("OP"), eq("SYSTEM"), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        );
    }
}
