package com.hospital.management.controller;

import com.hospital.management.dto.OpDashboardResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.OpDashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = OpDashboardController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class OpDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OpDashboardService opDashboardService;

    @Test
    void returnsOpDashboardPayload() throws Exception {
        LocalDate d = LocalDate.of(2026, 12, 9);
        OpDashboardResponse response = new OpDashboardResponse(
            d, d, "ALL", "ALL",
            12, 11, 7, 5,
            4, 3, 0,
            2, 3, 0,
            6, 6, 0,
            10, 2,
            9L, new BigDecimal("1400.00"),
            new BigDecimal("2200.00"), new BigDecimal("200.00"), new BigDecimal("2000.00"),
            new BigDecimal("1400.00"), new BigDecimal("600.00"), new BigDecimal("166.67"),
            10, 2, 1,
            2, 7, 3, 1, 5, 4,
            List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()
        );

        when(opDashboardService.getDashboard(
            eq("ALL"), eq("ALL"), eq(d), eq(d),
            isNull(), isNull(), isNull(), isNull(), isNull(), isNull()
        )).thenReturn(response);

        mockMvc.perform(get("/api/op/dashboard")
                .param("fromDate", "2026-12-09")
                .param("toDate", "2026-12-09"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalCount").value(12))
            .andExpect(jsonPath("$.newCount").value(7))
            .andExpect(jsonPath("$.oldCount").value(5))
            .andExpect(jsonPath("$.aadharLinkedCount").value(4))
            .andExpect(jsonPath("$.netCollection").value(2000.00));
    }
}
