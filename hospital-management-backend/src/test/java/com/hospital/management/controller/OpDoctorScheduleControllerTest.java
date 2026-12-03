package com.hospital.management.controller;

import com.hospital.management.dto.OpDoctorScheduleRequest;
import com.hospital.management.dto.OpDoctorScheduleResponse;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.OpDoctorScheduleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OpDoctorScheduleController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
    "app.jwt.secret=TestJwtSigningSecretKeyForCarePointHmsWebMvcSecurityTests64Bytes!",
    "app.jwt.expiration-ms=3600000"
})
class OpDoctorScheduleControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private AppUserRepository userRepository;
    @MockitoBean private OpDoctorScheduleService service;

    private String issueToken(long id, String username, String... permCodes) {
        AppRole role = new AppRole();
        role.setId(id);
        role.setCode("ROLE_" + id);
        role.setName("Role " + id);
        role.setActive(true);
        Set<AppPermission> perms = new HashSet<>();
        for (String pc : permCodes) {
            AppPermission p = new AppPermission();
            p.setCode(pc);
            p.setModule("OP");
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
    void listsAndCreatesDoctorSchedulesWithRbac() throws Exception {
        String opToken = issueToken(10L, "opdesk", "OP_REG");
        String adminToken = issueToken(1L, "admin", "ADMIN_MASTER");

        List<OpDoctorScheduleResponse> rows = List.of(
            new OpDoctorScheduleResponse(
                1L, 1L, "General Medicine", "GENMED", "Dr. Sangeetha", "Unit-1", "MONDAY",
                new BigDecimal("400.00"), true
            )
        );
        when(service.list(null, "General Medicine", "MONDAY", false)).thenReturn(rows);
        when(service.create(any(OpDoctorScheduleRequest.class))).thenReturn(rows);

        mockMvc.perform(get("/api/op/departments/schedules?specialization=General Medicine&dayOfWeek=MONDAY")
                .header("Authorization", "Bearer " + opToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].doctorName").value("Dr. Sangeetha"))
            .andExpect(jsonPath("$[0].unitName").value("Unit-1"))
            .andExpect(jsonPath("$[0].consultationFee").value(400.0));

        // OP_DESK cannot create schedule -> 403
        mockMvc.perform(post("/api/op/departments/schedules")
                .header("Authorization", "Bearer " + opToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"departmentId\":1,\"doctorName\":\"Dr. Sangeetha\",\"unitName\":\"Unit-1\",\"dayOfWeek\":\"MONDAY\",\"consultationFee\":400}"))
            .andExpect(status().isForbidden());

        // ADMIN_MASTER creates schedule -> 201
        mockMvc.perform(post("/api/op/departments/schedules")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"departmentId\":1,\"doctorName\":\"Dr. Sangeetha\",\"unitName\":\"Unit-1\",\"dayOfWeek\":\"MONDAY\",\"consultationFee\":400}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$[0].unitName").value("Unit-1"))
            .andExpect(jsonPath("$[0].consultationFee").value(400.0));
    }
}
