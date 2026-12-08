package com.hospital.management.controller;

import com.hospital.management.dto.*;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.PharmacyBillingService;
import com.hospital.management.service.PharmacyInventoryService;
import com.hospital.management.service.PharmacyMasterService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = PharmacyController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class PharmacyControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PharmacyMasterService masterService;
    @MockitoBean private PharmacyInventoryService inventoryService;
    @MockitoBean private PharmacyBillingService billingService;

    @Test
    void getDashboardReturnsMetrics() throws Exception {
        when(inventoryService.getDashboard()).thenReturn(new PharmacyDashboardResponse(
            8, 2, 500, 1, 1, 0, 3,
            new BigDecimal("1250.00"), new BigDecimal("1000.00"), 1,
            List.of(), List.of()
        ));

        mockMvc.perform(get("/api/pharmacy/dashboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activeMedicinesCount").value(8))
            .andExpect(jsonPath("$.todaySalesNet").value(1250.00));
    }

    @Test
    void createMedicineValidatesAndReturnsCreated() throws Exception {
        when(masterService.createMedicine(any())).thenReturn(new MedicineMasterResponse(
            1L, "MED-1", "Paracetamol", "Paracetamol", "TABLET", "Micro",
            "3004", new BigDecimal("5.00"), "OTC", "TAB", 10, 20,
            new BigDecimal("2.50"), new BigDecimal("2.50"), 0, true, true, LocalDateTime.now()
        ));

        mockMvc.perform(post("/api/pharmacy/medicines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemCode":"MED-1","name":"Paracetamol","category":"TABLET"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itemCode").value("MED-1"));

        mockMvc.perform(post("/api/pharmacy/medicines")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemCode":"","name":"","category":"TABLET"}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void createSaleReturnsCreatedBill() throws Exception {
        when(billingService.createSale(any())).thenReturn(new PharmacySaleResponse(
            10L, "PHM-20261206-0001", "OP", 5L, "PMRN-5", "OP-5", null,
            "Kiran Kumar", null, null, LocalDate.now(),
            new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("5.00"),
            new BigDecimal("105.00"), new BigDecimal("105.00"), BigDecimal.ZERO, BigDecimal.ZERO,
            "CASH", "PAID", null, LocalDateTime.now(), "pharmacist", List.of()
        ));

        mockMvc.perform(post("/api/pharmacy/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "encounterType":"OP",
                      "patientId":5,
                      "pmrn":"PMRN-5",
                      "items":[{"medicineId":1,"quantity":2}]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.billNo").value("PHM-20261206-0001"))
            .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void markDischargeClearanceReturnsUpdatedIpContext() throws Exception {
        when(billingService.setDischargePharmacyCleared("IP-2026-001", true)).thenReturn(
            new PharmacyIpContextResponse(
                55L, "IP-2026-001", "PMRN-1", "Ravi", "9999999999",
                "General Ward", "B-2", "Dr. Rao", "ADMITTED",
                "DS-1", "DRAFT", true, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                List.of(), List.of(), List.of(), List.of(), List.of()
            )
        );

        mockMvc.perform(post("/api/pharmacy/ip-clearance")
                .param("ipid", "IP-2026-001")
                .param("cleared", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pharmacyCleared").value(true));
    }
}
