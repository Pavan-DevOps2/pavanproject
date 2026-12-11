package com.hospital.management.controller;

import com.hospital.management.dto.PharmacyStoreDtos.*;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.PharmacyStoreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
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

@WebMvcTest({PharmacyStoreController.class})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
    "app.jwt.secret=TestJwtSigningSecretKeyForCarePointHmsWebMvcSecurityTests64Bytes!",
    "app.jwt.expiration-ms=1800000"
})
class PharmacyStoreControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private AppUserRepository userRepository;
    @MockitoBean private PharmacyStoreService storeService;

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
            p.setModule("PHARMACY");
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
    void enforcesProcurementRbacAndRequiresInvoiceOnGrn() throws Exception {
        String storeUserToken = tokenFor(201L, "storeuser", "STORE_MANAGER", "STORE_VIEW", "STORE_PROCUREMENT");
        mockMvc.perform(get("/api/pharmacy/store/purchase-orders")
                .header("Authorization", "Bearer " + storeUserToken))
            .andExpect(status().isForbidden());

        String pharmToken = tokenFor(202L, "pharmacist", "PHARMACIST", "PHARMACY_STOCK", "PHARMACY_MASTER");

        // Missing invoiceFileData -> 400 Bad Request
        mockMvc.perform(post("/api/pharmacy/store/grns")
                .header("Authorization", "Bearer " + pharmToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "supplierId": 1,
                      "items": [
                        {
                          "medicineId": 10,
                          "batchNo": "B1",
                          "expiryDate": "2028-12-31",
                          "receivedQty": 10,
                          "purchaseRate": 5.00
                        }
                      ]
                    }
                    """))
            .andExpect(status().isBadRequest());

        when(storeService.createPurchaseOrder(any())).thenReturn(new PharmacyPurchaseOrderResponse(
            1L, "PPO-202612110001", 1L, "MedLife", 1L, "Main Pharmacy Store",
            LocalDate.now(), null, "APPROVED", new BigDecimal("105.00"), new BigDecimal("5.00"),
            null, "pharmacist", null, List.of()
        ));

        mockMvc.perform(post("/api/pharmacy/store/purchase-orders")
                .header("Authorization", "Bearer " + pharmToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "supplierId": 1,
                      "items": [
                        { "medicineId": 10, "orderedQty": 20, "unitRate": 5.00, "gstPercent": 5.00 }
                      ]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.poNo").value("PPO-202612110001"));
    }
}
