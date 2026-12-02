package com.hospital.management.controller;

import com.hospital.management.dto.LabDepartmentResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabSampleTypeResponse;
import com.hospital.management.dto.LabTestResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.LabDepartmentService;
import com.hospital.management.service.LabParameterService;
import com.hospital.management.service.LabReportTemplateService;
import com.hospital.management.service.LabSampleTypeService;
import com.hospital.management.service.LabTestService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = {
        LabDepartmentController.class,
        LabSampleTypeController.class,
        LabTestController.class,
        LabParameterController.class,
        LabReportTemplateController.class
    },
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class LabMasterControllersTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private LabDepartmentService departmentService;
    @MockitoBean private LabSampleTypeService sampleTypeService;
    @MockitoBean private LabTestService testService;
    @MockitoBean private LabParameterService parameterService;
    @MockitoBean private LabReportTemplateService reportTemplateService;

    @Test
    void departmentAndSampleTypeEndpointsReturnPagedDataAndValidateInput() throws Exception {
        LabDepartmentResponse dept = new LabDepartmentResponse(
            1L, "HEM", "Hematology", "Blood counts", 1, true, LocalDateTime.now(), LocalDateTime.now()
        );
        when(departmentService.list(any(), any(), eq(0), eq(25))).thenReturn(
            new LabPageResponse<>(List.of(dept), 0, 25, 1, 1)
        );

        mockMvc.perform(get("/api/lab/departments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].code").value("HEM"))
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(post("/api/lab/departments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"\",\"name\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.code").exists());

        LabSampleTypeResponse sample = new LabSampleTypeResponse(
            1L, "WB-EDTA", "Whole Blood - EDTA", "Lavender Cap Tube", null, true,
            LocalDateTime.now(), LocalDateTime.now()
        );
        when(sampleTypeService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/lab/sample-types")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"sampleCode\":\"WB-EDTA\",\"sampleName\":\"Whole Blood - EDTA\",\"containerName\":\"Lavender Cap Tube\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sampleCode").value("WB-EDTA"));
    }

    @Test
    void testEndpointsCreateAndListTests() throws Exception {
        LabTestResponse test = new LabTestResponse(
            10L, "HEM001", "Complete Blood Count (CBC)", 1L, "HEM", "Hematology",
            "Routine", "MULTI_PARAMETER", 1L, "WB-EDTA", "Whole Blood - EDTA",
            2, new BigDecimal("350.00"), false, true, LocalDateTime.now(), LocalDateTime.now()
        );
        when(testService.list(any(), any(), any(), any(), any(), eq(0), eq(25))).thenReturn(
            new LabPageResponse<>(List.of(test), 0, 25, 1, 1)
        );

        mockMvc.perform(get("/api/lab/tests"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].testCode").value("HEM001"))
            .andExpect(jsonPath("$.content[0].departmentCode").value("HEM"));
    }
}
