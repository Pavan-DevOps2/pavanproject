package com.hospital.management.controller;

import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse.BloodBankDossier;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.IpCaseSheetDossierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = IpCaseSheetDossierController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class IpCaseSheetDossierControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IpCaseSheetDossierService dossierService;

    @Test
    void returnsDossierForIpid() throws Exception {
        IpAdmissionResponse adm = new IpAdmissionResponse(
            1L, "IP-20261209-0001", 10L, "OP-1", "UHID-1",
            LocalDateTime.now(), null, "ADMITTED", "Unit 1", "General Medicine", null,
            "Dr. Ramesh Kumar", "General", "NORMAL", "CASH", "GENERAL BED", "Male Ward", "MG-01",
            "Mr", "Raju", null, "K", "Mr Raju K", 38, "Male", null, null, null, null, null, null,
            null, null, null, false, null, "9999999999", null, null, null, null, null, null, null,
            "SYSTEM", LocalDateTime.now()
        );
        IpCaseSheetDossierResponse response = new IpCaseSheetDossierResponse(
            adm, "Dengue Fever", 4, null, List.of(), List.of(), List.of(), List.of(),
            List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
            new BloodBankDossier(List.of(), List.of(), List.of(), List.of()),
            null
        );

        when(dossierService.getDossier("IP-20261209-0001")).thenReturn(response);

        mockMvc.perform(get("/api/ip/admissions/IP-20261209-0001/case-sheet-dossier"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.admission.ipid").value("IP-20261209-0001"))
            .andExpect(jsonPath("$.provisionalDiagnosis").value("Dengue Fever"));
    }
}
