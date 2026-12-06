package com.hospital.management.service;

import com.hospital.management.dto.BulkInvestigationGenerateRequest;
import com.hospital.management.dto.BulkInvestigationGenerateResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabResultValueRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkInvestigationServiceTest {

    @Mock private OpConsultationRepository consultationRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private OpBillRepository opBillRepository;
    @Mock private OpBillItemRepository opBillItemRepository;
    @Mock private IpChargeRepository ipChargeRepository;
    @Mock private LabTestRepository labTestRepository;
    @Mock private LabOrderRepository labOrderRepository;
    @Mock private LabOrderTestRepository orderTestRepository;
    @Mock private LabResultValueRepository resultValueRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private LabTestSampleMappingRepository sampleMappingRepository;
    @Mock private LabTestParameterRepository parameterRepository;
    @Mock private LabReferenceRangeRepository rangeRepository;
    @Mock private LabTestReportMappingRepository reportMappingRepository;
    @Mock private LabReportParameterMappingRepository reportParamMappingRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private OpBillingService opBillingService;
    @Mock private IpBillingService ipBillingService;

    private LabOrderService labOrderService;
    private BulkInvestigationService bulkInvestigationService;

    @BeforeEach
    void setUp() {
        labOrderService = new LabOrderService(
            labOrderRepository, orderTestRepository, resultValueRepository,
            patientRepository, consultationRepository, admissionRepository,
            labTestRepository, sampleMappingRepository, parameterRepository,
            rangeRepository, reportMappingRepository, reportParamMappingRepository,
            serviceMasterRepository, ipBillingService
        );
        bulkInvestigationService = new BulkInvestigationService(
            consultationRepository, admissionRepository, opBillRepository, opBillItemRepository,
            ipChargeRepository, labTestRepository, labOrderRepository, serviceMasterRepository,
            opBillingService, labOrderService
        );
    }

    @Test
    void bulkOpInvestigationsCreateFreeZeroBillAndAutoVerifiedNormalReport() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-10");
        p.setTitle("Mrs");
        p.setFirstName("Ananya");
        p.setLastName("Rao");
        p.setAge(29);
        p.setAgeUnit("Y");
        p.setGender("Female");

        OpConsultation visit = new OpConsultation();
        visit.setId(100L);
        visit.setOpid("OP-100");
        visit.setPatient(p);
        visit.setDoctor("Dr. Anitha");
        visit.setSpecialization("General Medicine");
        visit.setRegistrationDate(LocalDate.of(2026, 12, 2));

        LabDepartment hem = new LabDepartment();
        hem.setId(1L);
        hem.setCode("HEM");
        hem.setName("Hematology");

        LabTest cbc = new LabTest();
        cbc.setId(5L);
        cbc.setTestCode("HEM001");
        cbc.setTestName("Complete Blood Count");
        cbc.setDepartment(hem);
        cbc.setTestType("MULTI_PARAMETER");
        cbc.setTestPrice(new BigDecimal("350.00"));

        LabTestParameter hb = new LabTestParameter();
        hb.setId(51L);
        hb.setParameterCode("CBC-HB");
        hb.setParameterName("Hemoglobin");
        hb.setUnit("g/dL");
        hb.setDataType("NUMERIC");
        hb.setActive(true);

        LabTestParameter hbsag = new LabTestParameter();
        hbsag.setId(52L);
        hbsag.setParameterCode("SER-HB");
        hbsag.setParameterName("Screening Result");
        hbsag.setDataType("DROPDOWN");
        hbsag.setAllowedOptions("Positive,Negative");
        hbsag.setActive(true);

        LabReferenceRange hbRange = new LabReferenceRange();
        hbRange.setGender("Female");
        hbRange.setNormalLow(new BigDecimal("12.0"));
        hbRange.setNormalHigh(new BigDecimal("15.5"));
        hbRange.setDisplayRange("12.0 - 15.5 g/dL");
        hbRange.setApproved(true);

        when(labTestRepository.findDetailedById(5L)).thenReturn(Optional.of(cbc));
        when(serviceMasterRepository.findAll()).thenReturn(List.of());
        when(consultationRepository.findAllById(List.of(100L))).thenReturn(List.of(visit));
        when(opBillingService.nextBillNo(any())).thenReturn("OPB-202612020001");
        when(opBillRepository.save(any())).thenAnswer(inv -> {
            OpBill b = inv.getArgument(0);
            b.setId(201L);
            return b;
        });
        when(opBillItemRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(labOrderRepository.findMaxOrderNoByPrefix(any())).thenReturn(Optional.empty());
        when(labOrderRepository.save(any())).thenAnswer(inv -> {
            LabOrder o = inv.getArgument(0);
            o.setId(301L);
            return o;
        });
        when(orderTestRepository.save(any())).thenAnswer(inv -> {
            LabOrderTest ot = inv.getArgument(0);
            if (ot.getId() == null) ot.setId(401L);
            return ot;
        });
        when(reportMappingRepository.findByTestIdDetailed(5L)).thenReturn(List.of());
        when(parameterRepository.findByTestIdOrdered(5L, false)).thenReturn(List.of(hb, hbsag));
        when(rangeRepository.findByParameterIdOrdered(51L, false)).thenReturn(List.of(hbRange));
        when(rangeRepository.findByParameterIdOrdered(52L, false)).thenReturn(List.of());
        when(resultValueRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        BulkInvestigationGenerateResponse response = bulkInvestigationService.generate(
            new BulkInvestigationGenerateRequest(
                "OP", List.of(5L), List.of(100L), 1, "ALL", null, null, null, null, true, null, "Dr. Chief"
            )
        );

        assertEquals(1, response.patientsProcessed());
        assertEquals(1, response.ordersVerified());
        verify(opBillRepository).save(argThat(bill ->
            "FREE".equals(bill.getPaymentMode())
                && bill.getGrossAmount().compareTo(BigDecimal.ZERO) == 0
                && bill.getNetAmount().compareTo(BigDecimal.ZERO) == 0
                && bill.getDueAmount().compareTo(BigDecimal.ZERO) == 0
        ));

        LabOrderResponse orderRes = response.generatedOrders().get(0);
        assertEquals("FREE", orderRes.billingStatus());
        assertEquals("VERIFIED", orderRes.status());
        assertEquals(1, orderRes.tests().size());
        LabOrderResponse.LabOrderTestDto testDto = orderRes.tests().get(0);
        assertEquals("VERIFIED", testDto.status());
        assertNotNull(testDto.collectedAt());
        assertNotNull(testDto.verifiedAt());

        BigDecimal hbVal = new BigDecimal(testDto.values().get(0).resultValue());
        assertTrue(hbVal.compareTo(new BigDecimal("12.0")) >= 0 && hbVal.compareTo(new BigDecimal("15.5")) <= 0);
        assertEquals("NORMAL", testDto.values().get(0).abnormalFlag());
        assertEquals("Negative", testDto.values().get(1).resultValue());
    }

    @Test
    void bulkIpInvestigationsCreateFreeZeroChargeAndAutoVerifiedReport() {
        Patient p = new Patient();
        p.setId(2L);
        p.setPmrn("PMRN-20");
        p.setTitle("Mr");
        p.setFirstName("Kiran");
        p.setLastName("Kumar");
        p.setAge(40);
        p.setAgeUnit("Y");
        p.setGender("Male");

        IpAdmission adm = new IpAdmission();
        adm.setId(20L);
        adm.setIpid("IP-20");
        adm.setPmrn("PMRN-20");
        adm.setPatient(p);
        adm.setDoctor("Dr. Mehta");
        adm.setWardName("General");
        adm.setBedNumber("G-01");
        adm.setStatus("ADMITTED");
        adm.setAdmitDateTime(LocalDateTime.now());

        LabDepartment mic = new LabDepartment();
        mic.setId(4L);
        mic.setCode("MIC");
        mic.setName("Microbiology");

        LabTest culture = new LabTest();
        culture.setId(9L);
        culture.setTestCode("MIC001");
        culture.setTestName("Urine Culture");
        culture.setDepartment(mic);
        culture.setTestType("CULTURE");

        when(labTestRepository.findDetailedById(9L)).thenReturn(Optional.of(culture));
        when(serviceMasterRepository.findAll()).thenReturn(List.of());
        when(admissionRepository.findAllById(List.of(20L))).thenReturn(List.of(adm));
        when(ipChargeRepository.save(any())).thenAnswer(inv -> {
            IpCharge chg = inv.getArgument(0);
            chg.setId(601L);
            return chg;
        });
        when(labOrderRepository.findMaxOrderNoByPrefix(any())).thenReturn(Optional.empty());
        when(labOrderRepository.save(any())).thenAnswer(inv -> {
            LabOrder o = inv.getArgument(0);
            o.setId(701L);
            return o;
        });
        when(orderTestRepository.save(any())).thenAnswer(inv -> {
            LabOrderTest ot = inv.getArgument(0);
            if (ot.getId() == null) ot.setId(801L);
            return ot;
        });
        when(reportMappingRepository.findByTestIdDetailed(9L)).thenReturn(List.of());
        when(parameterRepository.findByTestIdOrdered(9L, false)).thenReturn(List.of());

        LocalDateTime customTime = LocalDateTime.of(2026, 12, 3, 9, 15);
        BulkInvestigationGenerateResponse response = bulkInvestigationService.generate(
            new BulkInvestigationGenerateRequest(
                "IP", List.of(9L), List.of(20L), 1, "ALL", null, null, null, null, true, null, null,
                customTime
            )
        );

        assertEquals(1, response.patientsProcessed());
        verify(ipChargeRepository).save(argThat(chg ->
            chg.getUnitPrice().compareTo(BigDecimal.ZERO) == 0
                && chg.getNetAmount().compareTo(BigDecimal.ZERO) == 0
                && "LAB".equals(chg.getSourceType())
                && customTime.equals(chg.getChargeDate())
        ));
        LabOrderResponse orderRes = response.generatedOrders().get(0);
        assertEquals("FREE", orderRes.billingStatus());
        assertEquals("VERIFIED", orderRes.status());
        assertEquals(customTime, orderRes.orderDateTime());
        assertEquals("No pathogenic organism isolated", orderRes.tests().get(0).cultureOrganism());
    }
}
