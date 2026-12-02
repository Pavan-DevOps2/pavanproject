package com.hospital.management.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.dto.AddressRequest;
import com.hospital.management.dto.AddressResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.AddressService;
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
    controllers = AddressController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class AddressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AddressService service;

    @Test
    void listsActiveMasterAddresses() throws Exception {
        when(service.list(false, true)).thenReturn(List.of(
            new AddressResponse(
                1L, null, null, "Madhapur", "Madhapur", "Serilingampally",
                "Rangareddy", "Telangana", "India", "500081", "9876543210", true
            )
        ));

        mockMvc.perform(get("/api/addresses"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].locality").value("Madhapur"))
            .andExpect(jsonPath("$[0].pin").value("500081"));
    }

    @Test
    void createsMasterAddress() throws Exception {
        AddressResponse created = new AddressResponse(
            2L, null, null, "Gachibowli", "Gachibowli", "Serilingampally",
            "Rangareddy", "Telangana", "India", "500032", null, true
        );
        when(service.create(any(AddressRequest.class))).thenReturn(created);

        AddressRequest req = new AddressRequest(
            null, "Gachibowli", "Gachibowli", "Serilingampally", "Rangareddy",
            "Telangana", "India", "500032", null, true
        );

        mockMvc.perform(post("/api/addresses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.locality").value("Gachibowli"))
            .andExpect(jsonPath("$.district").value("Rangareddy"));
    }
}
