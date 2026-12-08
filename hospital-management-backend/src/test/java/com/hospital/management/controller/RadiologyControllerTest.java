package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos.*;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.RadiologyMasterService;
import com.hospital.management.service.RadiologyOrderService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = RadiologyController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class RadiologyControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private RadiologyMasterService masterService;
    @MockitoBean private RadiologyOrderService orderService;

    @Test
    void getDashboardReturnsMetricsAndMatrix() throws Exception {
        when(orderService.getDashboard(any(), any(), any(), any())).thenReturn(new DashboardResponse(
            LocalDate.now(),
            LocalDate.now(),
            6, 4, 2, 2, 1, 3, 1, 1, 0,
            List.of(new ModalityMatrixRow("XRAY", "Digital X-Ray", 1, 1, 0, 1, 2, 0, 1.2, 5)),
            List.of(),
            List.of()
        ));

        mockMvc.perform(get("/api/radiology/dashboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalOrders").value(6))
            .andExpect(jsonPath("$.modalityMatrix[0].modalityType").value("XRAY"));
    }

    @Test
    void createStudyValidatesAndReturnsCreated() throws Exception {
        when(masterService.createStudy(any())).thenReturn(new StudyResponse(
            1L, "RAD-CXR", "Chest X-Ray PA", 2L, "MOD-XRAY", "Digital X-Ray", "XRAY",
            "Chest", false, false, "Remove metal", 2,
            new BigDecimal("450.00"), new BigDecimal("450.00"), new BigDecimal("550.00"), new BigDecimal("650.00"), true
        ));

        mockMvc.perform(post("/api/radiology/studies")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "studyCode":"RAD-CXR",
                      "studyName":"Chest X-Ray PA",
                      "modalityId":2,
                      "opRate":450.00,
                      "ipGeneralRate":450.00,
                      "ipSpecialRate":550.00,
                      "ipIcuRate":650.00
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.studyCode").value("RAD-CXR"));

        mockMvc.perform(post("/api/radiology/studies")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"studyCode":"","studyName":""}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void listOrdersReturnsPagedResults() throws Exception {
        OrderResponse ord = new OrderResponse(
            10L, "RAD-20261208-0001", "ACC-20261208-0001", "OP", 5L, "PMRN-5",
            "Kiran Kumar", 35, "Y", "Male", "9999999999", "OP-5", null, null, null,
            "Dr. Rao", LocalDateTime.now(), "ROUTINE", "BILLED", "OPB-1",
            "Cough", "ORDERED", null, false, false, false, List.of()
        );
        when(orderService.listOrders(any(), any(), any(), any(), any(), any(), any(), any(), any(Integer.class), any(Integer.class)))
            .thenReturn(new LabPageResponse<>(List.of(ord), 0, 15, 1, 1));

        mockMvc.perform(get("/api/radiology/orders"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].radOrderNo").value("RAD-20261208-0001"));
    }
}
