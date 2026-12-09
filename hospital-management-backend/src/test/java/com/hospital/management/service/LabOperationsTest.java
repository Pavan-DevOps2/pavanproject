package com.hospital.management.service;

import com.hospital.management.dto.LabCriticalNotifyRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabRejectSampleRequest;
import com.hospital.management.dto.LabResultEntryRequest;
import com.hospital.management.dto.LabVerifyTestRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabResultValueRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LabOperationsTest {

    @Mock private LabOrderRepository orderRepository;
    @Mock private LabOrderTestRepository orderTestRepository;
    @Mock private LabResultValueRepository resultValueRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private OpConsultationRepository consultationRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private LabTestRepository testRepository;
    @Mock private LabTestSampleMappingRepository sampleMappingRepository;
    @Mock private LabTestParameterRepository parameterRepository;
    @Mock private LabReferenceRangeRepository rangeRepository;
    @Mock private LabTestReportMappingRepository reportMappingRepository;
    @Mock private LabReportParameterMappingRepository reportParamMappingRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private IpBillingService ipBillingService;

    private LabOrderService labOrderService;

    @BeforeEach
    void setUp() {
        labOrderService = new LabOrderService(
            orderRepository, orderTestRepository, resultValueRepository,
            patientRepository, consultationRepository, admissionRepository,
            testRepository, sampleMappingRepository, parameterRepository,
            rangeRepository, reportMappingRepository, reportParamMappingRepository,
            serviceMasterRepository, ipBillingService
        );
    }

    @Test
    void createsIpLabOrderWithAgeSexRangeAndPostsChargeToIpBilling() {
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPmrn("PMRN-1");
        patient.setTitle("Mrs");
        patient.setFirstName("Sita");
        patient.setLastName("Rao");
        patient.setAge(28);
        patient.setAgeUnit("Y");
        patient.setGender("Female");

        IpAdmission admission = new IpAdmission();
        admission.setId(20L);
        admission.setIpid("IP-20");
        admission.setPatient(patient);
        admission.setWardName("ICU Ward");
        admission.setBedNumber("ICU-1");
        admission.setBedType("ICU");
        admission.setDoctor("Dr. Rao");

        LabDepartment dept = new LabDepartment();
        dept.setName("Hematology");

        LabSampleType edta = new LabSampleType();
        edta.setSampleCode("WB-EDTA");
        edta.setSampleName("Whole Blood - EDTA");

        LabTest cbc = new LabTest();
        cbc.setId(5L);
        cbc.setTestCode("HEM001");
        cbc.setTestName("Complete Blood Count (CBC)");
        cbc.setDepartment(dept);
        cbc.setTestType("MULTI_PARAMETER");
        cbc.setDefaultSampleType(edta);
        cbc.setTestPrice(new BigDecimal("350.00"));

        LabTestParameter hb = new LabTestParameter();
        hb.setId(100L);
        hb.setTest(cbc);
        hb.setParameterCode("CBC-HB");
        hb.setParameterName("Hemoglobin");
        hb.setUnit("g/dL");
        hb.setDataType("NUMERIC");
        hb.setDisplayOrder(1);
        hb.setActive(true);

        LabReferenceRange maleRange = new LabReferenceRange();
        maleRange.setGender("MALE");
        maleRange.setNormalLow(new BigDecimal("13.0"));
        maleRange.setNormalHigh(new BigDecimal("17.0"));
        maleRange.setDisplayRange("13.0 - 17.0 g/dL");
        maleRange.setApproved(true);

        LabReferenceRange femaleRange = new LabReferenceRange();
        femaleRange.setGender("FEMALE");
        femaleRange.setNormalLow(new BigDecimal("12.0"));
        femaleRange.setNormalHigh(new BigDecimal("15.5"));
        femaleRange.setDisplayRange("12.0 - 15.5 g/dL");
        femaleRange.setApproved(true);

        ServiceMaster svc = new ServiceMaster();
        svc.setId(50L);
        svc.setCode("LAB-HEM001");
        svc.setIpIcuRate(new BigDecimal("455.00"));

        when(admissionRepository.findById(20L)).thenReturn(Optional.of(admission));
        when(orderRepository.findMaxOrderNoByPrefix(any())).thenReturn(Optional.empty());
        when(testRepository.findDetailedById(5L)).thenReturn(Optional.of(cbc));
        when(reportMappingRepository.findByTestIdDetailed(5L)).thenReturn(List.of());
        when(parameterRepository.findByTestIdOrdered(5L, false)).thenReturn(List.of(hb));
        when(rangeRepository.findByParameterIdOrdered(100L, false)).thenReturn(List.of(maleRange, femaleRange));
        when(serviceMasterRepository.findByLabTestId(5L)).thenReturn(Optional.of(svc));

        when(orderRepository.save(any())).thenAnswer(inv -> {
            LabOrder o = inv.getArgument(0);
            if (o.getId() == null) o.setId(10L);
            return o;
        });
        when(orderTestRepository.save(any())).thenAnswer(inv -> {
            LabOrderTest ot = inv.getArgument(0);
            if (ot.getId() == null) ot.setId(300L);
            return ot;
        });
        when(resultValueRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.findDetailedById(10L)).thenAnswer(inv -> {
            LabOrder o = new LabOrder();
            o.setId(10L);
            o.setLabOrderNo("IPL-202612020001");
            o.setEncounterType("IP");
            o.setPatient(patient);
            o.setPmrn("PMRN-1");
            o.setIpAdmission(admission);
            o.setIpid("IP-20");
            o.setWardName("ICU Ward");
            o.setBedNumber("ICU-1");
            o.setStatus("ORDERED");
            return Optional.of(o);
        });
        when(orderTestRepository.findByLabOrderIdOrdered(10L)).thenReturn(List.of());

        LabOrderResponse response = labOrderService.createOrder(new LabOrderCreateRequest(
            "IP", null, null, 20L, "IP-20", "Dr. Rao", "STAT", null, null, true, "Urgent", List.of(5L)
        ));

        assertEquals("IP", response.encounterType());
        verify(ipBillingService).postCharge(argThat(req ->
            req.unitPrice().compareTo(new BigDecimal("455.00")) == 0
                && "LAB".equals(req.sourceType())
        ));
        verify(resultValueRepository).saveAll(argThat(list -> {
            List<LabResultValue> items = (List<LabResultValue>) list;
            return items.size() == 1
                && "12.0 - 15.5 g/dL".equals(items.get(0).getReferenceRangeSnapshot());
        }));
    }

    @Test
    void resultEntryFlagsAbnormalValuesAndVerificationLocksBeforeResults() {
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPmrn("PMRN-1");
        patient.setFirstName("Aarav");

        LabOrder order = new LabOrder();
        order.setId(10L);
        order.setLabOrderNo("OPL-202612020001");
        order.setEncounterType("OP");
        order.setPatient(patient);
        order.setPmrn("PMRN-1");
        order.setStatus("ORDERED");

        LabTest test = new LabTest();
        test.setId(5L);

        LabOrderTest ot = new LabOrderTest();
        ot.setId(300L);
        ot.setLabOrder(order);
        ot.setLabTest(test);
        ot.setTestCodeSnapshot("HEM001");
        ot.setTestNameSnapshot("CBC");
        ot.setTestTypeSnapshot("MULTI_PARAMETER");
        ot.setStatus("PENDING");

        LabResultValue rv = new LabResultValue();
        rv.setId(400L);
        rv.setLabOrderTest(ot);
        rv.setParameterNameSnapshot("Hemoglobin");
        rv.setDataTypeSnapshot("NUMERIC");
        rv.setNormalLowSnapshot(new BigDecimal("13.0"));
        rv.setNormalHighSnapshot(new BigDecimal("17.0"));

        when(orderTestRepository.findDetailedById(300L)).thenReturn(Optional.of(ot));

        // Cannot verify while status is PENDING
        ResponseStatusException premature = assertThrows(ResponseStatusException.class, () ->
            labOrderService.verifyTest(300L, new LabVerifyTestRequest("Dr. Smith", null))
        );
        assertEquals(HttpStatus.BAD_REQUEST, premature.getStatusCode());

        when(resultValueRepository.findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(300L)).thenReturn(List.of(rv));
        when(orderTestRepository.findByLabOrderIdOrdered(10L)).thenReturn(List.of(ot));

        labOrderService.enterResults(300L, new LabResultEntryRequest(
            "Tech 1", null, null, null, null, null, null,
            List.of(new LabResultEntryRequest.ResultValueItem(400L, "9.5", "NORMAL", "Anemia"))
        ));

        assertEquals("LOW", rv.getAbnormalFlag());
        assertEquals("ENTERED", ot.getStatus());

        labOrderService.enterResults(300L, new LabResultEntryRequest(
            "Tech 1", null, null, null, null, null, null,
            List.of(new LabResultEntryRequest.ResultValueItem(400L, "19.2", "NORMAL", "High Hb"))
        ));
        assertEquals("HIGH", rv.getAbnormalFlag());

        labOrderService.enterResults(300L, new LabResultEntryRequest(
            "Tech 1", null, null, null, null, null, null,
            List.of(new LabResultEntryRequest.ResultValueItem(400L, "14.5", null, "Normal"))
        ));
        assertEquals("NORMAL", rv.getAbnormalFlag());

        labOrderService.verifyTest(300L, new LabVerifyTestRequest("Dr. Pathologist", "Confirmed"));
        assertEquals("VERIFIED", ot.getStatus());
        assertEquals("VERIFIED", order.getStatus());
    }

    @Test
    void rejectsSampleForRedrawAndLogsCriticalCallbackNotification() {
        Patient patient = new Patient();
        patient.setId(2L);
        patient.setPmrn("PMRN-2");
        patient.setFirstName("Meera");

        LabOrder order = new LabOrder();
        order.setId(11L);
        order.setLabOrderNo("IPL-202612090001");
        order.setEncounterType("IP");
        order.setPatient(patient);
        order.setPmrn("PMRN-2");
        order.setStatus("SAMPLE_COLLECTED");

        LabTest test = new LabTest();
        test.setId(8L);
        test.setTatHours(2);

        LabOrderTest ot = new LabOrderTest();
        ot.setId(301L);
        ot.setLabOrder(order);
        ot.setLabTest(test);
        ot.setTestCodeSnapshot("BIO001");
        ot.setTestNameSnapshot("Serum Electrolytes");
        ot.setTestTypeSnapshot("MULTI_PARAMETER");
        ot.setSampleBarcode("SMP-000301");
        ot.setStatus("COLLECTED");

        when(orderTestRepository.findDetailedById(301L)).thenReturn(Optional.of(ot));
        when(orderTestRepository.findByLabOrderIdOrdered(11L)).thenReturn(List.of(ot));
        when(resultValueRepository.findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(301L)).thenReturn(List.of());

        LabOrderResponse afterReject = labOrderService.rejectSample(
            301L,
            new LabRejectSampleRequest("Hemolyzed specimen", "Tech A")
        );
        assertEquals("ORDERED", afterReject.status());
        assertEquals("PENDING", ot.getStatus());
        assertTrue(Boolean.TRUE.equals(ot.getSampleRejected()));
        assertEquals(1, ot.getRedrawCount());
        assertEquals("SMP-000301-R1", ot.getSampleBarcode());
        assertNull(ot.getCollectedAt());

        labOrderService.collectSample(301L);
        assertEquals("COLLECTED", ot.getStatus());
        assertFalse(Boolean.TRUE.equals(ot.getSampleRejected()));
        assertEquals(1, ot.getRedrawCount());

        LabOrderResponse afterNotify = labOrderService.recordCriticalNotification(
            301L,
            new LabCriticalNotifyRequest("Dr. Rao", "Read-back confirmed", "Tech A")
        );
        assertEquals("Dr. Rao", afterNotify.tests().get(0).criticalNotifiedTo());
        assertNotNull(ot.getCriticalNotifiedAt());
    }
}
