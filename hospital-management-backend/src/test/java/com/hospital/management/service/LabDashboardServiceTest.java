package com.hospital.management.service;

import com.hospital.management.dto.LabDashboardResponse;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.LabResultValueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabDashboardServiceTest {

    @Mock private LabOrderTestRepository orderTestRepository;
    @Mock private LabResultValueRepository resultValueRepository;

    private LabDashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new LabDashboardService(orderTestRepository, resultValueRepository);
    }

    @Test
    void computesDepartmentMatrixTatCriticalAndRejectedMetrics() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        Patient p1 = new Patient();
        p1.setId(1L);
        p1.setPmrn("PMRN-10");
        p1.setFirstName("Raju");
        p1.setLastName("Kumar");

        LabOrder opOrder = new LabOrder();
        opOrder.setId(100L);
        opOrder.setLabOrderNo("OPL-202612090001");
        opOrder.setEncounterType("OP");
        opOrder.setPatient(p1);
        opOrder.setPmrn("PMRN-10");
        opOrder.setOpid("OP-100");
        opOrder.setOrderingDoctor("Dr. Nair");
        opOrder.setOrderDateTime(now.minusHours(5));
        opOrder.setPriority("STAT");
        opOrder.setStatus("IN_PROGRESS");

        LabTest cbc = new LabTest();
        cbc.setId(10L);
        cbc.setTatHours(2);
        cbc.setOutsourced(false);

        LabOrderTest otPendingStat = new LabOrderTest();
        otPendingStat.setId(201L);
        otPendingStat.setLabOrder(opOrder);
        otPendingStat.setLabTest(cbc);
        otPendingStat.setTestNameSnapshot("CBC");
        otPendingStat.setDepartmentNameSnapshot("Hematology");
        otPendingStat.setSampleNameSnapshot("Whole Blood - EDTA");
        otPendingStat.setSampleCodeSnapshot("WB-EDTA");
        otPendingStat.setSampleBarcode("SMP-000201-R1");
        otPendingStat.setStatus("PENDING");
        otPendingStat.setSampleRejected(true);
        otPendingStat.setSampleRejectionReason("Clotted sample");
        otPendingStat.setRedrawCount(1);

        LabOrder ipOrder = new LabOrder();
        ipOrder.setId(101L);
        ipOrder.setLabOrderNo("IPL-202612090001");
        ipOrder.setEncounterType("IP");
        ipOrder.setPatient(p1);
        ipOrder.setPmrn("PMRN-10");
        ipOrder.setIpid("IP-200");
        ipOrder.setWardName("ICU");
        ipOrder.setBedNumber("B-1");
        ipOrder.setOrderingDoctor("Dr. Rao");
        ipOrder.setOrderDateTime(now.minusMinutes(90));
        ipOrder.setPriority("ROUTINE");
        ipOrder.setStatus("VERIFIED");

        LabTest troponin = new LabTest();
        troponin.setId(11L);
        troponin.setTatHours(4);
        troponin.setOutsourced(true);

        LabOrderTest otVerified = new LabOrderTest();
        otVerified.setId(202L);
        otVerified.setLabOrder(ipOrder);
        otVerified.setLabTest(troponin);
        otVerified.setTestNameSnapshot("Troponin-I");
        otVerified.setDepartmentNameSnapshot("Biochemistry");
        otVerified.setSampleNameSnapshot("Serum");
        otVerified.setSampleCodeSnapshot("SERUM");
        otVerified.setSampleBarcode("SMP-000202");
        otVerified.setStatus("VERIFIED");
        otVerified.setCollectedAt(now.minusMinutes(75));
        otVerified.setEnteredAt(now.minusMinutes(45));
        otVerified.setVerifiedAt(now.minusMinutes(30));

        LabResultValue critVal = new LabResultValue();
        critVal.setId(501L);
        critVal.setLabOrderTest(otVerified);
        critVal.setParameterNameSnapshot("Troponin-I");
        critVal.setResultValue("4.8");
        critVal.setUnitSnapshot("ng/mL");
        critVal.setAbnormalFlag("CRITICAL_HIGH");

        when(orderTestRepository.findForDashboard(any(), any(), any()))
            .thenReturn(List.of(otPendingStat, otVerified));
        when(resultValueRepository.findCriticalValuesForOrderTests(anyCollection()))
            .thenReturn(List.of(critVal));

        LabDashboardResponse resp = dashboardService.getDashboard(today, today, null, null, null);

        assertEquals(2L, resp.totalOrders());
        assertEquals(1L, resp.opOrders());
        assertEquals(1L, resp.ipOrders());
        assertEquals(2L, resp.totalTests());
        assertEquals(1L, resp.pendingCollectionCount());
        assertEquals(1L, resp.verifiedCount());
        assertEquals(1L, resp.statPendingTests());
        assertEquals(1L, resp.overdueTatCount());
        assertEquals(1L, resp.criticalAlertsCount());
        assertEquals(1L, resp.criticalUnnotifiedCount());
        assertEquals(1L, resp.rejectedSamplesCount());
        assertEquals(1L, resp.totalRedrawsCount());
        assertEquals(1L, resp.outsourcedCount());
        assertEquals(0L, resp.outsourcedPendingCount());

        assertEquals(2, resp.departmentMatrix().size());
        assertEquals(2, resp.sampleTypeBreakdown().size());
        assertEquals(1, resp.urgentQueue().size());
        assertEquals(1, resp.criticalAlerts().size());
        assertEquals(1, resp.rejectedSamples().size());
        assertEquals(1, resp.outsourcedTests().size());
        assertEquals(100.0, resp.tatBreakdown().withinSlaPercent());
        assertTrue(resp.tatBreakdown().avgOrderToCollectMinutes() >= 14.0);
    }
}
