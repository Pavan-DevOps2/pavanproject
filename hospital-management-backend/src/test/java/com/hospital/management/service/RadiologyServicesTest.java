package com.hospital.management.service;

import com.hospital.management.dto.RadiologyDtos.*;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyModality;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.entity.RadiologyOrderItem;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.RadiologyModalityRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.repository.RadiologyReportTemplateRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RadiologyServicesTest {

    @Mock private RadiologyModalityRepository modalityRepository;
    @Mock private RadiologyStudyRepository studyRepository;
    @Mock private RadiologyReportTemplateRepository templateRepository;
    @Mock private ServiceCategoryRepository serviceCategoryRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private RadiologyOrderRepository orderRepository;
    @Mock private RadiologyOrderItemRepository itemRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private OpConsultationRepository consultationRepository;
    @Mock private IpAdmissionRepository ipAdmissionRepository;

    private RadiologyMasterService masterService;
    private RadiologyOrderService orderService;

    @BeforeEach
    void setUp() {
        masterService = new RadiologyMasterService(
            modalityRepository, studyRepository, templateRepository, serviceCategoryRepository, serviceMasterRepository
        );
        orderService = new RadiologyOrderService(
            orderRepository, itemRepository, studyRepository, modalityRepository,
            patientRepository, consultationRepository, ipAdmissionRepository
        );
    }

    private RadiologyModality sampleCtModality() {
        RadiologyModality m = new RadiologyModality();
        m.setId(1L);
        m.setModalityCode("MOD-CT");
        m.setModalityName("64-Slice CT");
        m.setModalityType("CT");
        m.setRoomLocation("CT Suite 1");
        m.setDefaultTatHours(4);
        m.setActive(true);
        return m;
    }

    private RadiologyStudy sampleContrastCtStudy(RadiologyModality mod) {
        RadiologyStudy s = new RadiologyStudy();
        s.setId(10L);
        s.setStudyCode("RAD-CT-CECT-ABD");
        s.setStudyName("CECT Whole Abdomen");
        s.setModality(mod);
        s.setBodyPart("Abdomen");
        s.setContrastApplicable(true);
        s.setConsentRequired(true);
        s.setTatHours(4);
        s.setOpRate(new BigDecimal("5500.00"));
        s.setIpGeneralRate(new BigDecimal("5500.00"));
        s.setIpSpecialRate(new BigDecimal("6200.00"));
        s.setIpIcuRate(new BigDecimal("6800.00"));
        s.setActive(true);
        return s;
    }

    @Test
    void createOrderScheduleSafetyCheckScanReportVerifyAndDashboard() {
        RadiologyModality mod = sampleCtModality();
        RadiologyStudy study = sampleContrastCtStudy(mod);

        Patient p = new Patient();
        p.setId(5L);
        p.setPmrn("PMRN-005");
        p.setOpid("OP-005");
        p.setFirstName("Asha");
        p.setLastName("Rao");
        p.setDoctor("Dr. Nair");
        p.setDataSource("ACTUAL");

        when(patientRepository.findById(5L)).thenReturn(Optional.of(p));
        when(studyRepository.findDetailedById(10L)).thenReturn(Optional.of(study));
        when(orderRepository.findMaxOrderNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(orderRepository.existsByRadOrderNo(anyString())).thenReturn(false);
        when(orderRepository.findMaxAccessionNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(orderRepository.existsByAccessionNo(anyString())).thenReturn(false);

        RadiologyOrder[] savedOrder = new RadiologyOrder[1];
        RadiologyOrderItem[] savedItem = new RadiologyOrderItem[1];
        when(orderRepository.save(any())).thenAnswer(inv -> {
            RadiologyOrder o = inv.getArgument(0);
            if (o.getId() == null) o.setId(100L);
            savedOrder[0] = o;
            return o;
        });
        when(itemRepository.save(any())).thenAnswer(inv -> {
            RadiologyOrderItem it = inv.getArgument(0);
            if (it.getId() == null) it.setId(200L);
            savedItem[0] = it;
            return it;
        });

        OrderResponse created = orderService.createOrder(new OrderCreateRequest(
            "OP", 5L, "OP-005", null, null, "Dr. Nair", "STAT", "BILLED",
            "OPB-20261208-0001", "Severe abdominal pain", null, List.of(10L)
        ));

        assertEquals("ORDERED", created.status());
        assertEquals("STAT", created.priority());
        assertTrue(created.radOrderNo().startsWith("RAD-"));
        assertTrue(created.accessionNo().startsWith("ACC-"));
        assertEquals(1, created.items().size());

        when(itemRepository.findDetailedById(200L)).thenReturn(Optional.of(savedItem[0]));
        when(itemRepository.findByRadOrderIdOrderByIdAsc(100L)).thenReturn(List.of(savedItem[0]));

        // Safety gate: contrast CT requires consent + allergy screening + creatinine/eGFR for IV contrast
        ResponseStatusException safetyEx = assertThrows(ResponseStatusException.class, () ->
            orderService.completeScan(200L, new ScanCompleteRequest(
                "Tech Ravi", LocalDateTime.now(), "IV", "Iohexol 80ml",
                false, null, "NEGATIVE", false, "DLP 420", 2, null, null
            ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, safetyEx.getStatusCode());

        OrderResponse scheduled = orderService.scheduleItem(200L, new ScheduleItemRequest(
            LocalDateTime.now().plusMinutes(15), "CT Suite 1", false,
            "IV", "Iohexol 80ml", true, "0.9 mg/dL (eGFR 88)", "NEGATIVE", true
        ));
        assertEquals("SCHEDULED", scheduled.status());

        OrderResponse scanned = orderService.completeScan(200L, new ScanCompleteRequest(
            "Tech Ravi", LocalDateTime.now(), "IV", "Iohexol 80ml",
            true, "0.9 mg/dL (eGFR 88)", "NEGATIVE", true, "DLP 420 mGy*cm", 1, "pacs://study/200", "Smooth scan"
        ));
        assertEquals("SCAN_COMPLETED", scanned.status());

        OrderResponse reported = orderService.saveReport(200L, new ReportEntryRequest(
            "Helical CECT of abdomen and pelvis with IV contrast.",
            "Acute appendicitis with periappendiceal fat stranding.",
            "Acute uncomplicated appendicitis.",
            "Urgent surgical consult.",
            true,
            "Dr. Nair (17:40)",
            "Dr. Sen (JR)"
        ));
        assertEquals("REPORTED", reported.status());
        assertTrue(reported.hasCriticalFinding());

        OrderResponse verified = orderService.verifyReport(200L, new VerifyReportRequest(
            "Dr. Verma (Consultant Radiologist)", null, null, null, null, null, null
        ));
        assertEquals("VERIFIED", verified.status());
        assertEquals("Dr. Verma (Consultant Radiologist)", verified.items().get(0).verifiedBy());

        when(orderRepository.search(any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(List.of(savedOrder[0]));
        when(itemRepository.findByOrderIds(List.of(100L))).thenReturn(List.of(savedItem[0]));
        when(modalityRepository.search(null, true)).thenReturn(List.of(mod));

        DashboardResponse dash = orderService.getDashboard(LocalDate.now(), LocalDate.now(), null, "ALL");
        assertEquals(1, dash.totalOrders());
        assertEquals(1, dash.opOrders());
        assertEquals(1, dash.verifiedCount());
        assertEquals(1, dash.criticalFindingsCount());
        assertEquals(1, dash.modalityMatrix().size());
        assertEquals("CT", dash.modalityMatrix().get(0).modalityType());
        assertEquals(1, dash.modalityMatrix().get(0).verifiedCount());
    }
}
