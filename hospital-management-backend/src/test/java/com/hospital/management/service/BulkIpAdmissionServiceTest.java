package com.hospital.management.service;

import com.hospital.management.dto.BulkIpGenerationRequest;
import com.hospital.management.dto.BulkIpGenerationResponse;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.WardBedRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkIpAdmissionServiceTest {

    @Mock private OpConsultationRepository consultationRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpDepartmentRepository departmentRepository;
    @Mock private IpWardRepository wardRepository;
    @Mock private WardBedRepository wardBedRepository;
    @Mock private IpAdmissionService ipAdmissionService;

    private BulkIpAdmissionService service;

    @BeforeEach
    void setUp() {
        service = new BulkIpAdmissionService(
            consultationRepository, admissionRepository, departmentRepository,
            wardRepository, wardBedRepository, ipAdmissionService
        );
    }

    private OpConsultation bulkOp(long patientId, String gender, int age, String spec) {
        Patient p = new Patient();
        p.setId(patientId);
        p.setPmrn("PMRN-20261201000" + patientId);
        p.setOpid("OP-20261201000" + patientId);
        p.setTitle("Male".equals(gender) ? "Mr" : "Ms");
        p.setFirstName("Bulk" + patientId);
        p.setLastName("Patient");
        p.setAge(age);
        p.setGender(gender);
        p.setAddress("Hyderabad");
        p.setDataSource("SYSTEM");

        OpConsultation c = new OpConsultation();
        c.setId(100L + patientId);
        c.setPatient(p);
        c.setOpid("OP-20261201000" + patientId);
        c.setRegistrationDate(LocalDate.now());
        c.setPatientType("General");
        c.setSpecialization(spec);
        c.setDoctor("Dr. Ramesh Kumar");
        c.setUnitName("Unit 1");
        c.setFeeType("Cash");
        c.setDataSource("SYSTEM");
        c.setCreatedAt(LocalDateTime.now());
        return c;
    }

    private WardBed availableBed(long id, String ward, String bedNum) {
        WardBed b = new WardBed();
        b.setId(id);
        b.setWardName(ward);
        b.setBedNumber(bedNum);
        b.setBedType("GENERAL BED");
        b.setStatus("AVAILABLE");
        return b;
    }

    @Test
    void admitsSeparateMaleAndFemaleFromBulkOpPatientsOnly() {
        OpConsultation m1 = bulkOp(1L, "Male", 30, "General Medicine");
        OpConsultation m2 = bulkOp(2L, "Male", 40, "General Medicine");
        OpConsultation f1 = bulkOp(3L, "Female", 28, "General Medicine");

        IpWard maleWard = new IpWard();
        maleWard.setWardName("MEDICINE MALE-U-1");
        maleWard.setDepartmentName("General Medicine");

        IpWard femaleWard = new IpWard();
        femaleWard.setWardName("MEDICINE FEMALE-U-1");
        femaleWard.setDepartmentName("General Medicine");

        WardBed mb1 = availableBed(10L, "MEDICINE MALE-U-1", "MM1-01");
        WardBed mb2 = availableBed(11L, "MEDICINE MALE-U-1", "MM1-02");
        WardBed fb1 = availableBed(12L, "MEDICINE FEMALE-U-1", "MF1-01");

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of(m1, m2, f1));
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(maleWard, femaleWard));
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of(mb1, mb2, fb1));

        AtomicLong ipSeq = new AtomicLong(1);
        when(ipAdmissionService.generateNextIpid(any())).thenAnswer(inv -> "IP-20261201000" + ipSeq.getAndIncrement());

        AtomicLong idSeq = new AtomicLong(50);
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> {
            IpAdmission a = inv.getArgument(0);
            a.setId(idSeq.getAndIncrement());
            a.setCreatedAt(LocalDateTime.now());
            return a;
        });

        BulkIpGenerationRequest req = new BulkIpGenerationRequest(List.of(
            new BulkIpGenerationRequest.DepartmentGenderCount("General Medicine", 2, 1)
        ));

        BulkIpGenerationResponse res = service.generate(req);

        assertEquals(3, res.totalAdmitted());
        assertEquals(2, res.totalMaleAdmitted());
        assertEquals(1, res.totalFemaleAdmitted());
        assertEquals("SYSTEM", res.dataSource());
        assertEquals("OCCUPIED", mb1.getStatus());
        assertEquals("OCCUPIED", mb2.getStatus());
        assertEquals("OCCUPIED", fb1.getStatus());
    }

    @Test
    void rejectsWhenNotEnoughBulkOpPatientsOrBeds() {
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of());
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of());
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of());

        BulkIpGenerationRequest req = new BulkIpGenerationRequest(List.of(
            new BulkIpGenerationRequest.DepartmentGenderCount("General Medicine", 1, 0)
        ));

        assertThrows(ResponseStatusException.class, () -> service.generate(req));
    }

    @Test
    void excludesPreviousDayBulkOpPatientsByDefault() {
        OpConsultation yesterday = bulkOp(9L, "Male", 35, "General Medicine");
        yesterday.setRegistrationDate(LocalDate.now().minusDays(1));

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of(yesterday));
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of());
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of());

        var summary = service.getSummary();
        assertEquals(0, summary.totalEligibleMale());
        assertEquals(0, summary.totalEligibleFemale());
    }

    @Test
    void excludesDisabledDepartmentsFromSummaryAndRejectsDisabledGenerate() {
        IpDepartment activeDept = new IpDepartment();
        activeDept.setId(1L);
        activeDept.setName("General Medicine");
        activeDept.setActive(true);

        IpDepartment disabledDept = new IpDepartment();
        disabledDept.setId(2L);
        disabledDept.setName("Cardiology");
        disabledDept.setActive(false);

        IpWard activeWard = new IpWard();
        activeWard.setWardName("GEN-WARD-1");
        activeWard.setDepartmentName("General Medicine");
        activeWard.setActive(true);

        IpWard disabledDeptWard = new IpWard();
        disabledDeptWard.setWardName("CARD-WARD-1");
        disabledDeptWard.setDepartmentName("Cardiology");
        disabledDeptWard.setActive(true);

        WardBed activeBed = availableBed(1L, "GEN-WARD-1", "GW-01");
        WardBed disabledDeptBed = availableBed(2L, "CARD-WARD-1", "CW-01");

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of());
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(activeWard, disabledDeptWard));
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of(activeBed, disabledDeptBed));
        when(departmentRepository.findAllByOrderByNameAsc()).thenReturn(List.of(activeDept, disabledDept));

        var summary = service.getSummary();
        assertEquals(1, summary.departments().size());
        assertEquals("General Medicine", summary.departments().get(0).department());
        assertEquals(1, summary.totalAvailableBeds());

        when(departmentRepository.findByNameIgnoreCase("Cardiology"))
            .thenReturn(java.util.Optional.of(disabledDept));

        BulkIpGenerationRequest req = new BulkIpGenerationRequest(List.of(
            new BulkIpGenerationRequest.DepartmentGenderCount("Cardiology", 1, 0)
        ));
        assertThrows(ResponseStatusException.class, () -> service.generate(req));
    }

    @Test
    void generateUsesCustomAdmitDateTimeWhenProvided() {
        LocalDateTime customTime = LocalDateTime.of(2026, 12, 2, 11, 45);
        OpConsultation bulkOp = bulkOp(31L, "Male", 40, "General Medicine");
        bulkOp.setRegistrationDate(customTime.toLocalDate());

        IpDepartment dept = new IpDepartment();
        dept.setId(1L);
        dept.setName("General Medicine");
        dept.setActive(true);

        IpWard maleWard = new IpWard();
        maleWard.setWardName("MEDICINE MALE-U-1");
        maleWard.setDepartmentName("General Medicine");
        maleWard.setActive(true);

        WardBed mb1 = availableBed(101L, "MEDICINE MALE-U-1", "MM1-01");

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of(bulkOp));
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(maleWard));
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of(mb1));
        when(ipAdmissionService.generateNextIpid(customTime.toLocalDate())).thenReturn("IP-202612020001");
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> {
            IpAdmission a = inv.getArgument(0);
            a.setId(500L);
            return a;
        });

        BulkIpGenerationRequest req = new BulkIpGenerationRequest(
            List.of(new BulkIpGenerationRequest.DepartmentGenderCount("General Medicine", 1, 0)),
            customTime
        );
        BulkIpGenerationResponse res = service.generate(req);

        assertEquals(1, res.totalAdmitted());
        assertEquals(customTime, res.admittedPatients().get(0).admitDateTime());
        assertEquals(customTime, res.admittedPatients().get(0).createdAt());
    }

    @Test
    void summaryUsesOnlyActiveOpDepartmentsWhenRepositoryIsPresent() {
        OpDepartmentRepository opDeptRepo = mock(OpDepartmentRepository.class);
        service.setOpDepartmentRepository(opDeptRepo);

        OpDepartment opMed = new OpDepartment();
        opMed.setId(1L);
        opMed.setName("General Medicine");
        opMed.setActive(true);

        when(opDeptRepo.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(opMed));
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of());
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of());
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of());

        var summary = service.getSummary(true, LocalDate.now());
        assertEquals(1, summary.departments().size());
        assertEquals("General Medicine", summary.departments().get(0).department());
        verify(departmentRepository, never()).findAllByOrderByNameAsc();
    }

    @Test
    void rejectsFutureAdmitDateTime() {
        BulkIpGenerationRequest req = new BulkIpGenerationRequest(
            List.of(new BulkIpGenerationRequest.DepartmentGenderCount("General Medicine", 1, 0)),
            LocalDateTime.now().plusHours(2)
        );
        assertThrows(ResponseStatusException.class, () -> service.generate(req));
    }

    @Test
    void appliesExplicitModelCaseSheetWhenSelectedInBulkIpRequest() {
        ModelCaseSheetExecutionService execService = mock(ModelCaseSheetExecutionService.class);
        ClinicalModelCaseSheetRepository sheetRepo = mock(ClinicalModelCaseSheetRepository.class);
        service.setModelCaseSheetExecutionService(execService);
        service.setModelCaseSheetRepository(sheetRepo);

        ClinicalModelCaseSheet chosenSheet = new ClinicalModelCaseSheet();
        chosenSheet.setId(42L);
        chosenSheet.setCaseSheetCode("CS-GMED-001");
        chosenSheet.setDiagnosisName("Dengue Fever");
        chosenSheet.setSpecialization("General Medicine");

        OpConsultation bulkOp = bulkOp(41L, "Male", 30, "General Medicine");
        IpWard maleWard = new IpWard();
        maleWard.setWardName("MEDICINE MALE-U-1");
        maleWard.setDepartmentName("General Medicine");
        maleWard.setActive(true);
        WardBed mb1 = availableBed(201L, "MEDICINE MALE-U-1", "MM1-01");

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(consultationRepository.findByDataSourceWithPatient("SYSTEM")).thenReturn(List.of(bulkOp));
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(maleWard));
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of(mb1));
        when(ipAdmissionService.generateNextIpid(any())).thenReturn("IP-202612090042");
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(sheetRepo.findById(42L)).thenReturn(java.util.Optional.of(chosenSheet));

        BulkIpGenerationRequest req = new BulkIpGenerationRequest(
            List.of(new BulkIpGenerationRequest.DepartmentGenderCount("General Medicine", 1, 0, 42L)),
            null
        );
        BulkIpGenerationResponse res = service.generate(req);

        assertEquals(1, res.totalAdmitted());
        verify(execService).applyOnAdmission(any(IpAdmission.class), eq(chosenSheet));
        verify(execService, never()).findMatchingCaseSheet(anyString(), anyString(), any());
    }
}
