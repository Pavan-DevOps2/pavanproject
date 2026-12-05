package com.hospital.management.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.dto.IpAdmissionRequest;
import com.hospital.management.dto.IpTransferRequest;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.IpAdmissionService;
import com.hospital.management.service.IpReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = IpAdmissionController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class IpAdmissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IpAdmissionService ipService;

    @MockitoBean
    private IpReportService ipReportService;

    @Test
    void admitRequiresMandatoryWardAndBed() throws Exception {
        IpAdmissionRequest invalid = new IpAdmissionRequest(
            "OP-1", "PMRN-1", null, "Unit 1", "General Medicine", null, "Dr. Ramesh Kumar",
            "General", "NORMAL", "CASH", "GENERAL BED", "", "",
            null, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null,
            null, null, null, null
        );
        mockMvc.perform(post("/api/ip/admissions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.wardName").exists())
            .andExpect(jsonPath("$.errors.bedNumber").exists())
            .andExpect(jsonPath("$.errors.mobileNumber").exists());
    }

    @Test
    void transferRequiresAllMandatoryFields() throws Exception {
        IpTransferRequest invalid = new IpTransferRequest("IP-1", "", "", "", "", "");
        mockMvc.perform(post("/api/ip/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.requestedBedType").exists())
            .andExpect(jsonPath("$.errors.allottedBedType").exists())
            .andExpect(jsonPath("$.errors.tariffToBill").exists())
            .andExpect(jsonPath("$.errors.toWardName").exists())
            .andExpect(jsonPath("$.errors.toBedNumber").exists());
    }
}
