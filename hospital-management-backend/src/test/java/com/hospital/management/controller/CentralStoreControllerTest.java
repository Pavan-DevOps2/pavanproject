package com.hospital.management.controller;

import com.hospital.management.dto.CentralStoreDtos.*;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.CentralStoreService;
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

@WebMvcTest({CentralStoreController.class})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
    "app.jwt.secret=TestJwtSigningSecretKeyForCarePointHmsWebMvcSecurityTests64Bytes!",
    "app.jwt.expiration-ms=1800000"
})
class CentralStoreControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private AppUserRepository userRepository;
    @MockitoBean private CentralStoreService storeService;

    private String tokenFor(long id, String username, String roleCode, String... permCodes) {
        AppRole role = new AppRole();
        role.setId(id);
        role.setCode(roleCode);
        role.setName(roleCode);
        role.setActive(true);
        Set<AppPermission> perms = new HashSet<>();
        for (String pc : permCodes) {
            AppPermission p = new AppPermission();
            p.setCode(pc);
            p.setModule("STORE");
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
    void enforcesCentralStoreRbacAndServesDashboard() throws Exception {
        String opToken = tokenFor(101L, "opdesk", "OP_DESK", "OP_REG", "BILLING_OP");
        mockMvc.perform(get("/api/central-store/dashboard")
                .header("Authorization", "Bearer " + opToken))
            .andExpect(status().isForbidden());

        String storeToken = tokenFor(102L, "storemgr", "STORE_MANAGER", "STORE_VIEW", "STORE_MASTER", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT");
        when(storeService.getDashboard()).thenReturn(new StoreDashboardResponse(
            12L, 8L, 1200L,
            new BigDecimal("45000.00"), new BigDecimal("30000.00"), new BigDecimal("15000.00"),
            3L, 1L, 2L, 0L, 4L, 1L, List.of()
        ));

        mockMvc.perform(get("/api/central-store/dashboard")
                .header("Authorization", "Bearer " + storeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalActiveItems").value(12))
            .andExpect(jsonPath("$.totalHospitalStockValue").value(45000.00));

        String nurseToken = tokenFor(103L, "nurse", "NURSE", "STORE_VIEW", "STORE_INDENT");
        when(storeService.createIndent(any())).thenReturn(new StoreIndentResponse(
            10L, "IND-202612110001", 2L, "STR-ICU", "ICU Store", "WARD",
            1L, "Central Store", "ROUTINE", "REPLENISHMENT", null, "SUBMITTED",
            "nurse", null, null, null, null, List.of()
        ));
        mockMvc.perform(post("/api/central-store/indents")
                .header("Authorization", "Bearer " + nurseToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"requestingStoreId":2,"priority":"ROUTINE","items":[{"itemId":1,"requestedQty":10}]}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.indentNo").value("IND-202612110001"));

        mockMvc.perform(post("/api/central-store/indents/10/decide")
                .header("Authorization", "Bearer " + nurseToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"action":"APPROVE"}
                    """))
            .andExpect(status().isForbidden());

        when(storeService.listSuppliers(null, true)).thenReturn(List.of(
            new StoreSupplierResponse(1L, "CSUP-1", "MedTech", "Ravi", "9848011111", null, null, null, "30 Days", true)
        ));
        mockMvc.perform(get("/api/central-store/suppliers?activeOnly=true")
                .header("Authorization", "Bearer " + storeToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].supplierCode").value("CSUP-1"));
    }
}
