package com.hospital.management.service;

import com.hospital.management.dto.LabOperationReportResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.LabOrderTestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabReportServiceTest {

    @Mock
    private LabOrderTestRepository orderTestRepository;

    private LabReportService service;

    @BeforeEach
    void setUp() {
        service = new LabReportService(orderTestRepository);
    }

    @Test
    void opLabReportFiltersAndAggregatesByDepartmentBillingAndStatus() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-10");
        p.setTitle("Mr");
        p.setFirstName("Rohan");
        p.setLastName("Verma");
        p.setAge(34);
        p.setAgeUnit("Y");
        p.setGender("Male");
        p.setCity("Hyderabad");

        OpConsultation visit = new OpConsultation();
        visit.setId(10L);
        visit.setOpid("OP-10");
        visit.setSpecialization("General Medicine");
        visit.setDoctor("Dr. Rao");
        visit.setPatientType("General");
        visit.setUnitName("Unit 1");
        visit.setFeeType("Cash");
        visit.setDataSource("ACTUAL");

        LabOrder billedOrder = new LabOrder();
        billedOrder.setId(100L);
        billedOrder.setLabOrderNo("OPL-202612020001");
        billedOrder.setEncounterType("OP");
        billedOrder.setPatient(p);
        billedOrder.setPmrn("PMRN-10");
        billedOrder.setOpid("OP-10");
        billedOrder.setConsultation(visit);
        billedOrder.setOrderingDoctor("Dr. Rao");
        billedOrder.setPriority("STAT");
        billedOrder.setBillingStatus("BILLED");
        billedOrder.setBillRefNo("OPB-1");
        billedOrder.setOrderDateTime(LocalDateTime.of(2026, 12, 2, 10, 0));

        LabTest cbc = new LabTest();
        cbc.setId(5L);

        LabOrderTest ot1 = new LabOrderTest();
        ot1.setId(1001L);
        ot1.setLabOrder(billedOrder);
        ot1.setLabTest(cbc);
        ot1.setTestCodeSnapshot("HEM001");
        ot1.setTestNameSnapshot("Complete Blood Count");
        ot1.setDepartmentNameSnapshot("Hematology");
        ot1.setTestTypeSnapshot("MULTI_PARAMETER");
        ot1.setSampleNameSnapshot("Whole Blood - EDTA");
        ot1.setSampleBarcode("SMP-001001");
        ot1.setStatus("VERIFIED");

        LabOrder freeOrder = new LabOrder();
        freeOrder.setId(101L);
        freeOrder.setLabOrderNo("OPL-202612020002");
        freeOrder.setEncounterType("OP");
        freeOrder.setPatient(p);
        freeOrder.setPmrn("PMRN-10");
        freeOrder.setOpid("OP-10");
        freeOrder.setConsultation(visit);
        freeOrder.setOrderingDoctor("Dr. Rao");
        freeOrder.setPriority("ROUTINE");
        freeOrder.setBillingStatus("FREE");
        freeOrder.setBillRefNo("OPB-2");
        freeOrder.setOrderDateTime(LocalDateTime.of(2026, 12, 2, 11, 0));

        LabOrderTest ot2 = new LabOrderTest();
        ot2.setId(1002L);
        ot2.setLabOrder(freeOrder);
        ot2.setLabTest(cbc);
        ot2.setTestCodeSnapshot("BIO001");
        ot2.setTestNameSnapshot("Liver Function Test");
        ot2.setDepartmentNameSnapshot("Clinical Biochemistry");
        ot2.setTestTypeSnapshot("MULTI_PARAMETER");
        ot2.setSampleNameSnapshot("Serum");
        ot2.setSampleBarcode("AUTO-001002");
        ot2.setStatus("PENDING");

        when(orderTestRepository.findForLabReport(eq("OP"), any(), any())).thenReturn(List.of(ot1, ot2));

        LabOperationReportResponse full = service.getLabReport(
            "OP", "ALL", null, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, "labDepartment"
        );

        assertEquals(2, full.totalOrders());
        assertEquals(2, full.totalTests());
        assertEquals(1, full.verifiedTests());
        assertEquals(1, full.pendingTests());
        assertEquals(1, full.billedTests());
        assertEquals(1, full.freeBulkTests());
        assertEquals(1, full.statTests());
        assertEquals(2, full.breakdown().size());

        LabOperationReportResponse filtered = service.getLabReport(
            "OP", "ACTUAL", null, null, "SMP-001001", "Hematology", null, "Blood Count",
            "Whole Blood - EDTA", "MULTI_PARAMETER", "VERIFIED", "BILLED", "STAT",
            "General Medicine", "Dr. Rao", null, null, null, "General", "Unit 1", "Cash", "Hyderabad", "billingStatus"
        );

        assertEquals(1, filtered.totalTests());
        assertEquals("BILLED", filtered.breakdown().get(0).label());
    }

    @Test
    void ipLabReportFiltersByWardAndBedType() {
        Patient p = new Patient();
        p.setId(2L);
        p.setPmrn("PMRN-20");
        p.setTitle("Mrs");
        p.setFirstName("Priya");
        p.setLastName("Nair");

        IpAdmission adm = new IpAdmission();
        adm.setId(20L);
        adm.setIpid("IP-20");
        adm.setPatient(p);
        adm.setStatus("ADMITTED");
        adm.setSpecialization("Cardiology");
        adm.setDoctor("Dr. Mehta");
        adm.setWardName("ICU Ward");
        adm.setBedNumber("ICU-01");
        adm.setBedType("ICU");
        adm.setDataSource("SYSTEM");

        LabOrder order = new LabOrder();
        order.setId(200L);
        order.setLabOrderNo("IPL-202612020001");
        order.setEncounterType("IP");
        order.setPatient(p);
        order.setPmrn("PMRN-20");
        order.setIpid("IP-20");
        order.setIpAdmission(adm);
        order.setWardName("ICU Ward");
        order.setBedNumber("ICU-01");
        order.setOrderingDoctor("Dr. Mehta");
        order.setPriority("ROUTINE");
        order.setBillingStatus("FREE");
        order.setOrderDateTime(LocalDateTime.of(2026, 12, 2, 12, 0));

        LabTest t = new LabTest();
        t.setId(9L);

        LabOrderTest ot = new LabOrderTest();
        ot.setId(2001L);
        ot.setLabOrder(order);
        ot.setLabTest(t);
        ot.setTestCodeSnapshot("MIC001");
        ot.setTestNameSnapshot("Urine Culture");
        ot.setDepartmentNameSnapshot("Microbiology");
        ot.setTestTypeSnapshot("CULTURE");
        ot.setStatus("VERIFIED");

        when(orderTestRepository.findForLabReport(eq("IP"), any(), any())).thenReturn(List.of(ot));

        LabOperationReportResponse res = service.getLabReport(
            "IP", "SYSTEM", null, null, null, "Microbiology", null, null,
            null, "CULTURE", "VERIFIED", "FREE", "ROUTINE", "Cardiology", "Dr. Mehta",
            "ICU Ward", "ICU", "ADMITTED", null, null, null, null, "wardName"
        );

        assertEquals(1, res.totalTests());
        assertEquals(1, res.systemCount());
        assertEquals("ICU Ward", res.breakdown().get(0).label());
    }
}
