package com.hospital.management.controller;

import com.hospital.management.dto.ConsultationSummaryRow;
import com.hospital.management.dto.RegistrationReportResponse;
import com.hospital.management.dto.ReportItemResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.ReportService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = ReportController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void getRegistrationReportSupportsSourceFilter() throws Exception {
        ReportItemResponse item = new ReportItemResponse(
            1L, 1L, "PMRN-202612010001", "OP-202612010001", "NEW", "SYSTEM",
            LocalDate.of(2026, 12, 1), "Mr Aarav Sharma", 30, "Y", "Male", LocalDate.of(1996, 1, 1),
            "9848000001", "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "New",
            "Hyderabad", null, null, null, null, "Hyderabad", "Telangana", "India", null, null, null, null, false, null, LocalDateTime.now()
        );
        RegistrationReportResponse response = new RegistrationReportResponse(
            "ALL",
            "SYSTEM",
            "specialization",
            1,
            1,
            0,
            0,
            1,
            1,
            List.of(new ConsultationSummaryRow("General Medicine", 1, 1, 0, 1)),
            List.of(item)
        );

        when(reportService.getRegistrationReport(
            eq("ALL"), eq("SYSTEM"), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq("specialization")
        )).thenReturn(response);

        mockMvc.perform(get("/api/reports/registrations")
                .param("type", "ALL")
                .param("source", "SYSTEM"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dataSource").value("SYSTEM"))
            .andExpect(jsonPath("$.systemCount").value(1))
            .andExpect(jsonPath("$.records[0].dataSource").value("SYSTEM"));
    }

    @Test
    void getRegistrationReportSupportsAddressFilter() throws Exception {
        ReportItemResponse item = new ReportItemResponse(
            1L, 1L, "PMRN-202612010001", "OP-202612010001", "NEW", "ACTUAL",
            LocalDate.of(2026, 12, 1), "Mr Aarav Sharma", 30, "Y", "Male", LocalDate.of(1996, 1, 1),
            "9848000001", "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "New",
            "Madhapur", "Madhapur", null, null, "Hyderabad", "Hyderabad", "Telangana", "India", "500081", null, null, null, false, null, LocalDateTime.now()
        );
        RegistrationReportResponse response = new RegistrationReportResponse(
            "ALL", "ALL", "specialization", 1, 1, 0, 1, 0, 1,
            List.of(new ConsultationSummaryRow("General Medicine", 1, 1, 0, 1)),
            List.of(item)
        );

        when(reportService.getRegistrationReport(
            eq("ALL"), eq("ALL"), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq("Madhapur"), eq("specialization")
        )).thenReturn(response);

        mockMvc.perform(get("/api/reports/registrations")
                .param("address", "Madhapur"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalCount").value(1))
            .andExpect(jsonPath("$.records[0].locality").value("Madhapur"));
    }
}
