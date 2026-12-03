package com.hospital.management.controller;

import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.ServiceMasterResponse;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.IpBillingService;
import com.hospital.management.service.OpBillingService;
import com.hospital.management.service.ServiceMasterService;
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
    controllers = {
        ServiceMasterController.class,
        OpBillingController.class,
        IpBillingController.class
    },
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class BillingControllersTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ServiceMasterService serviceMasterService;
    @MockitoBean private OpBillingService opBillingService;
    @MockitoBean private IpBillingService ipBillingService;

    @Test
    void serviceAndOpBillEndpointsWork() throws Exception {
        ServiceMasterResponse svc = new ServiceMasterResponse(
            1L, "LAB-HEM001", "Complete Blood Count (CBC)", 2L, "LAB", "Laboratory",
            10L, "HEM001", new BigDecimal("350.00"), new BigDecimal("350.00"),
            new BigDecimal("402.50"), new BigDecimal("455.00"), BigDecimal.ZERO, "Cash", true
        );
        when(serviceMasterService.listServices(any(), any(), any(), any(), eq(0), eq(25)))
            .thenReturn(new LabPageResponse<>(List.of(svc), 0, 25, 1, 1));

        mockMvc.perform(get("/api/billing/services"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].code").value("LAB-HEM001"))
            .andExpect(jsonPath("$.content[0].feeType").value("Cash"));

        OpBillResponse bill = new OpBillResponse(
            1L, "OPB-202612020001", 1L, "PMRN-1", "Mr Aarav Sharma", 30, "Y", "Male", "9848000001",
            "OP-1", LocalDate.of(2026, 12, 2), new BigDecimal("350.00"), BigDecimal.ZERO, BigDecimal.ZERO,
            new BigDecimal("350.00"), new BigDecimal("350.00"), BigDecimal.ZERO, "CASH", "PAID", null,
            LocalDateTime.now(), List.of(), List.of()
        );
        when(opBillingService.createBill(any())).thenReturn(bill);

        mockMvc.perform(post("/api/billing/op/bills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "patientId": 1,
                      "opid": "OP-1",
                      "paymentMode": "CASH",
                      "items": [{"itemName": "CBC", "quantity": 1, "unitPrice": 350.00}]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.billNo").value("OPB-202612020001"))
            .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void ipBillingLedgerEndpointWorks() throws Exception {
        IpBillingLedgerResponse ledger = new IpBillingLedgerResponse(
            20L, "IP-20", "PMRN-1", "OP-1", "Mrs Priya Nair", 32, "Y", "Female", "9848000002",
            "ADMITTED", "General Ward", "GEN-01", "General", "GENERAL MEDICINE", "Dr. Rao",
            LocalDateTime.now(), new BigDecimal("800.00"), BigDecimal.ZERO, new BigDecimal("800.00"),
            new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("500.00"),
            new BigDecimal("300.00"), BigDecimal.ZERO, List.of(), List.of(), List.of()
        );
        when(ipBillingService.getLedger(20L)).thenReturn(ledger);

        mockMvc.perform(get("/api/billing/ip/admissions/20/ledger"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ipid").value("IP-20"))
            .andExpect(jsonPath("$.estimatedNetDue").value(300.00));
    }
}
