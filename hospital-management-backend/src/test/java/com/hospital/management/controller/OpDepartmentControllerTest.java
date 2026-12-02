package com.hospital.management.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.dto.OpDepartmentRequest;
import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.OpDepartmentService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = OpDepartmentController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class OpDepartmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OpDepartmentService service;

    @Test
    void listsActiveOpDepartments() throws Exception {
        when(service.list(false)).thenReturn(List.of(
            new OpDepartmentResponse(
                1L, "General Medicine", "GENMED",
                List.of("Dr. Ramesh Kumar", "Dr. Anitha Rao"),
                "Dr. Ramesh Kumar, Dr. Anitha Rao", null, null, true
            )
        ));

        mockMvc.perform(get("/api/op/departments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("General Medicine"))
            .andExpect(jsonPath("$[0].doctors[0]").value("Dr. Ramesh Kumar"));
    }

    @Test
    void createsOpDepartment() throws Exception {
        OpDepartmentResponse created = new OpDepartmentResponse(
            5L, "Dermatology", "DERM",
            List.of(), "", 12, null, true
        );
        when(service.create(any(OpDepartmentRequest.class))).thenReturn(created);

        OpDepartmentRequest req = new OpDepartmentRequest(
            "Dermatology", "DERM", null, 12, null, true
        );

        mockMvc.perform(post("/api/op/departments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Dermatology"))
            .andExpect(jsonPath("$.code").value("DERM"))
            .andExpect(jsonPath("$.minAge").value(12));
    }
}
