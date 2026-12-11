package com.hospital.management.service;

import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.dto.PatientUpdateRequest;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private OpConsultationRepository consultationRepository;

    @Mock
    private OpDepartmentRepository opDepartmentRepository;

    private PatientService service;
    private String todayStr;

    @BeforeEach
    void setUp() {
        service = new PatientService(patientRepository, consultationRepository, opDepartmentRepository);
        todayStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private OpDepartment opDept(String name, Integer maxAge) {
        OpDepartment dept = new OpDepartment();
        dept.setName(name);
        dept.setMaxAge(maxAge);
        dept.setActive(true);
        return dept;
    }

    @Test
    void registerCreatesPatientAndInitialConsultation() {
        PatientRequest req = new PatientRequest(
            "Mr", "Rohan", null, "Sharma", 34, "Y", "  Male  ", LocalDate.of(1992, 5, 10),
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "  Cash  ",
            new BigDecimal("300.00"), new BigDecimal("50.00"), null,
            "  Suresh  ", "Lakshmi", "9876543210", "Hindu", "12 MG Road", "Central",
            "Madhapur", "Serilingampally", "Serilingampally", "Rangareddy",
            "Hyderabad", "Telangana", "India", "500081", "Initial visit", "123456789012", "12-3456-7890-1234", "Married", true, "MLC-2026-01"
        );

        when(opDepartmentRepository.findByNameIgnoreCase("General Medicine"))
            .thenReturn(Optional.of(opDept("General Medicine", null)));
        when(patientRepository.countByRegistrationDate(any())).thenReturn(0L);
        when(patientRepository.findMaxPmrnByPrefix(todayStr)).thenReturn(Optional.empty());
        when(consultationRepository.findMaxOpidByPrefix(todayStr)).thenReturn(Optional.empty());
        when(patientRepository.findMaxOpidByPrefix(todayStr)).thenReturn(Optional.empty());
        when(patientRepository.existsByPmrn(any())).thenReturn(false);
        when(consultationRepository.existsByOpid(any())).thenReturn(false);
        when(patientRepository.existsByOpid(any())).thenReturn(false);

        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(1L);
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });
        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(10L);
            if (c.getCreatedAt() == null) c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        PatientResponse res = service.register(req);

        assertEquals(todayStr + "0001", res.pmrn());
        assertEquals(todayStr + "0001", res.opid());
        assertEquals("Male", res.gender());
        assertEquals("Cash", res.feeType());
        assertEquals("Suresh", res.fatherName());
        assertEquals("Madhapur", res.locality());
        assertEquals("Serilingampally", res.village());
        assertEquals("Serilingampally", res.mandal());
        assertEquals("Rangareddy", res.district());
        assertEquals("500081", res.pin());
        assertEquals("123456789012", res.aadharNumber());
        assertEquals("12-3456-7890-1234", res.abhaId());
        assertEquals("Married", res.maritalStatus());
        assertTrue(res.mlc());
        assertEquals("MLC-2026-01", res.mlcNumber());
        assertEquals(new BigDecimal("300.00"), res.consultationFee());
        assertEquals(new BigDecimal("50.00"), res.charity());
        assertEquals(new BigDecimal("250.00"), res.netAmount());
        assertEquals(1, res.consultations().size());
        assertEquals(todayStr + "0001", res.consultations().get(0).opid());
        assertEquals(new BigDecimal("250.00"), res.consultations().get(0).netAmount());
    }

    @Test
    void addConsultationKeepsPmrnAndDemographicsUnchangedAndCreatesNewOpid() {
        Patient existing = new Patient();
        existing.setId(1L);
        existing.setPmrn(todayStr + "0001");
        existing.setOpid(todayStr + "0001");
        existing.setRegistrationDate(LocalDate.now());
        existing.setTitle("Mr");
        existing.setFirstName("Pavan");
        existing.setLastName("Kumar");
        existing.setAge(30);
        existing.setGender("Male");
        existing.setPatientType("General");
        existing.setSpecialization("General Medicine");
        existing.setDoctor("Dr. Ramesh Kumar");
        existing.setUnitName("Unit 1");
        existing.setFeeType("Cash");
        existing.setCaseType("New");
        existing.setAddress("Hyderabad");
        existing.setCreatedAt(LocalDateTime.now().minusHours(2));

        OpConsultation firstVisit = new OpConsultation();
        firstVisit.setId(10L);
        firstVisit.setPatient(existing);
        firstVisit.setOpid(todayStr + "0001");
        firstVisit.setRegistrationDate(LocalDate.now());
        firstVisit.setPatientType("General");
        firstVisit.setSpecialization("General Medicine");
        firstVisit.setDoctor("Dr. Ramesh Kumar");
        firstVisit.setUnitName("Unit 1");
        firstVisit.setFeeType("Cash");
        firstVisit.setCaseType("New");
        firstVisit.setCreatedAt(existing.getCreatedAt());

        when(patientRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(opDepartmentRepository.findByNameIgnoreCase("Cardiology"))
            .thenReturn(Optional.of(opDept("Cardiology", null)));
        when(consultationRepository.findMaxOpidByPrefix(todayStr))
            .thenReturn(Optional.of(todayStr + "0001"));
        when(patientRepository.findMaxOpidByPrefix(todayStr))
            .thenReturn(Optional.of(todayStr + "0001"));
        when(consultationRepository.existsByOpid(any())).thenReturn(false);
        when(patientRepository.existsByOpid(any())).thenReturn(false);

        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(11L);
            c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        ConsultationRequest req = new ConsultationRequest(
            "Corporate", "Cardiology", "Dr. Suresh Reddy", "Unit 2", "Insurance", null, null, "Follow-up"
        );

        when(consultationRepository.findByPatientIdOrderByCreatedAtDescIdDesc(1L)).thenAnswer(inv -> {
            OpConsultation secondVisit = new OpConsultation();
            secondVisit.setId(11L);
            secondVisit.setPatient(existing);
            secondVisit.setOpid(todayStr + "0002");
            secondVisit.setRegistrationDate(LocalDate.now());
            secondVisit.setPatientType("Corporate");
            secondVisit.setSpecialization("Cardiology");
            secondVisit.setDoctor("Dr. Suresh Reddy");
            secondVisit.setUnitName("Unit 2");
            secondVisit.setFeeType("Insurance");
            secondVisit.setCaseType("Follow-up");
            secondVisit.setCreatedAt(LocalDateTime.now());
            return List.of(secondVisit, firstVisit);
        });

        OldRegistrationResponse response = service.addConsultation(1L, req);

        verify(patientRepository, never()).save(any());
        ArgumentCaptor<OpConsultation> savedCaptor = ArgumentCaptor.forClass(OpConsultation.class);
        verify(consultationRepository).save(savedCaptor.capture());

        OpConsultation saved = savedCaptor.getValue();
        assertEquals(todayStr + "0002", saved.getOpid());
        assertEquals(existing, saved.getPatient());
        assertEquals("Corporate", saved.getPatientType());
        assertEquals("Cardiology", saved.getSpecialization());
        assertEquals("Dr. Suresh Reddy", saved.getDoctor());
        assertEquals("Unit 2", saved.getUnitName());
        assertEquals("Insurance", saved.getFeeType());
        assertEquals("Follow-up", saved.getCaseType());

        assertEquals(todayStr + "0001", response.consultation().pmrn());
        assertEquals(todayStr + "0002", response.consultation().opid());
        assertEquals(todayStr + "0001", response.patient().pmrn());
        assertEquals(2, response.patient().consultations().size());
        assertEquals(todayStr + "0002", response.patient().consultations().get(0).opid());
        assertEquals(todayStr + "0001", response.patient().consultations().get(1).opid());
    }

    @Test
    void addConsultationThrowsNotFoundForMissingPatient() {
        when(patientRepository.findById(999L)).thenReturn(Optional.empty());
        ConsultationRequest req = new ConsultationRequest(
            "General", "Cardiology", "Dr. Suresh Reddy", "Unit 1", "Cash", null, null, "Review"
        );
        assertThrows(ResponseStatusException.class, () -> service.addConsultation(999L, req));
    }

    @Test
    void registerRejectsPediatricsOverAge14() {
        when(opDepartmentRepository.findByNameIgnoreCase("Pediatrics"))
            .thenReturn(Optional.of(opDept("Pediatrics", 14)));
        PatientRequest req = new PatientRequest(
            "Mr", "Rohan", null, "Sharma", 15, "Y", "Male", LocalDate.of(2011, 5, 10),
            "General", "Pediatrics", "Dr. Lakshmi", "Unit 1", "Cash", null, null, null,
            "Suresh", null, "9876543210", null, "12 MG Road", null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null
        );
        assertThrows(ResponseStatusException.class, () -> service.register(req));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void addConsultationRejectsPediatricsForPatientOverAge14() {
        Patient adult = new Patient();
        adult.setId(2L);
        adult.setAge(25);
        when(patientRepository.findById(2L)).thenReturn(Optional.of(adult));
        when(opDepartmentRepository.findByNameIgnoreCase("Pediatrics"))
            .thenReturn(Optional.of(opDept("Pediatrics", 14)));

        ConsultationRequest req = new ConsultationRequest(
            "General", "Pediatrics", "Dr. Lakshmi", "Unit 1", "Cash", null, null, "Review"
        );
        assertThrows(ResponseStatusException.class, () -> service.addConsultation(2L, req));
        verify(consultationRepository, never()).save(any());
    }

    @Test
    void registerRejectsUnknownOpDepartment() {
        when(opDepartmentRepository.findByNameIgnoreCase("UnknownDept")).thenReturn(Optional.empty());
        PatientRequest req = new PatientRequest(
            "Mr", "Rohan", null, "Sharma", 30, "Y", "Male", LocalDate.of(1996, 5, 10),
            "General", "UnknownDept", "Dr. On Duty", "Unit 1", "Cash", null, null, null,
            "Suresh", null, "9876543210", null, "12 MG Road", null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null
        );
        assertThrows(ResponseStatusException.class, () -> service.register(req));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerRejectsPatientBelowMinAge() {
        OpDepartment geriatrics = opDept("Geriatrics", null);
        geriatrics.setMinAge(60);
        when(opDepartmentRepository.findByNameIgnoreCase("Geriatrics"))
            .thenReturn(Optional.of(geriatrics));

        PatientRequest req = new PatientRequest(
            "Mr", "Rohan", null, "Sharma", 45, "Y", "Male", LocalDate.of(1981, 5, 10),
            "General", "Geriatrics", "Dr. On Duty", "Unit 1", "Cash", null, null, null,
            "Suresh", null, "9876543210", null, "12 MG Road", null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null
        );
        assertThrows(ResponseStatusException.class, () -> service.register(req));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerRejectsCharityExceedingConsultationFee() {
        when(opDepartmentRepository.findByNameIgnoreCase("General Medicine"))
            .thenReturn(Optional.of(opDept("General Medicine", null)));

        PatientRequest req = new PatientRequest(
            "Mr", "Rohan", null, "Sharma", 30, "Y", "Male", LocalDate.of(1996, 5, 10),
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            new BigDecimal("100.00"), new BigDecimal("150.00"), null,
            "Suresh", null, "9876543210", null, "12 MG Road", null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null
        );
        assertThrows(ResponseStatusException.class, () -> service.register(req));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerAllowsPediatricsInfantInMonths() {
        when(opDepartmentRepository.findByNameIgnoreCase("Pediatrics"))
            .thenReturn(Optional.of(opDept("Pediatrics", 14)));
        when(patientRepository.countByRegistrationDate(any())).thenReturn(0L);
        when(patientRepository.findMaxPmrnByPrefix(todayStr)).thenReturn(Optional.empty());
        when(consultationRepository.findMaxOpidByPrefix(todayStr)).thenReturn(Optional.empty());
        when(patientRepository.findMaxOpidByPrefix(todayStr)).thenReturn(Optional.empty());
        when(patientRepository.existsByPmrn(any())).thenReturn(false);
        when(consultationRepository.existsByOpid(any())).thenReturn(false);
        when(patientRepository.existsByOpid(any())).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(5L);
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });
        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(50L);
            if (c.getCreatedAt() == null) c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        PatientRequest req = new PatientRequest(
            "Baby", "Ananya", null, "Rao", 18, "M", "Female", null,
            "General", "Pediatrics", "Dr. Lakshmi", "Unit 1", "Cash", null, null, "New",
            "Venkatesh", null, "9876543210", null, "12 MG Road", null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null
        );
        PatientResponse res = service.register(req);

        assertEquals(18, res.age());
        assertEquals("M", res.ageUnit());
    }

    @Test
    void updatePatientUpdatesDemographicsAndKeepsPmrnAndOpid() {
        Patient existing = new Patient();
        existing.setId(7L);
        existing.setPmrn(todayStr + "0007");
        existing.setOpid(todayStr + "0007");
        existing.setRegistrationDate(LocalDate.now());
        existing.setTitle("Mr");
        existing.setFirstName("Old");
        existing.setLastName("Name");
        existing.setAge(29);
        existing.setAgeUnit("Y");
        existing.setPatientType("General");
        existing.setAddress("Old Address");

        when(patientRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));
        when(consultationRepository.findByPatientIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of());

        PatientResponse updated = service.updatePatient(7L, new PatientUpdateRequest(
            "Mr", "Updated", null, "Kumar", 31, "Y", "Male", LocalDate.of(1995, 4, 15),
            "Corporate", "Suresh", null, "9988776655", "Hindu", "New Street",
            "Gachibowli", "Gachibowli", "Gopanpally", "Serilingampally", "Rangareddy", "Hyderabad",
            "Telangana", "India", "500032", "Updated record", "123456789012", "12-1234-1234-1234",
            "Married", true, "MLC-99"
        ));

        assertEquals(todayStr + "0007", updated.pmrn());
        assertEquals(todayStr + "0007", updated.opid());
        assertEquals("Updated", updated.firstName());
        assertEquals("9988776655", updated.mobileNumber());
        assertEquals("Married", updated.maritalStatus());
        assertTrue(updated.mlc());
        assertEquals("MLC-99", updated.mlcNumber());
    }

    @Test
    void searchUsesBoundedPageableAndCapsLimitAt100() {
        when(patientRepository.search(eq("raju"), any(Pageable.class))).thenReturn(List.of());

        service.search("  raju  ");
        verify(patientRepository).search("raju", PageRequest.of(0, 50));

        service.search("raju", 500);
        verify(patientRepository).search("raju", PageRequest.of(0, 100));
    }

    @Test
    void searchFastPrefixShortCircuitsFullScanSearchWhenMatchesFound() {
        Patient p = new Patient();
        p.setId(55L);
        p.setPmrn("202612110001");
        p.setOpid("202612110001");
        p.setFirstName("Raju");
        p.setLastName("Rao");
        p.setMobileNumber("9876543210");
        p.setAddress("Hyderabad");
        p.setPatientType("General");
        p.setSpecialization("General Medicine");
        p.setDoctor("Dr. A");
        p.setUnitName("Unit 1");

        when(patientRepository.searchFastPrefix("98765", PageRequest.of(0, 50))).thenReturn(List.of(p));
        when(consultationRepository.findByPatientIdInOrderByCreatedAtDescIdDesc(List.of(55L))).thenReturn(List.of());

        List<PatientResponse> res = service.search("98765");
        assertEquals(1, res.size());
        assertEquals("202612110001", res.get(0).pmrn());
        verify(patientRepository, never()).search(anyString(), any(Pageable.class));
    }

    @Test
    void startupBackfillAvoidsLoadingAllPatientsIntoMemory() {
        when(patientRepository.findPatientsNeedingBackfill(PageRequest.of(0, 200))).thenReturn(List.of());
        when(consultationRepository.findMissingMetadata(PageRequest.of(0, 200))).thenReturn(List.of());

        service.backfillInitialConsultations();

        verify(patientRepository, never()).findAll();
        verify(patientRepository).backfillMissingDataSource();
        verify(consultationRepository).backfillMissingDataSource();
        verify(patientRepository).findPatientsNeedingBackfill(PageRequest.of(0, 200));
    }
}
