package com.hospital.management.service;

import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.dto.ReportItemResponse;
import com.hospital.management.entity.BulkPatientPool;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.BulkPatientPoolRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkRegistrationServiceTest {

    @Mock
    private BulkPatientPoolRepository poolRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private OpConsultationRepository consultationRepository;

    @Mock
    private OpDepartmentRepository opDepartmentRepository;

    @Mock
    private PatientService patientService;

    private BulkRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new BulkRegistrationService(
            poolRepository, patientRepository, consultationRepository, opDepartmentRepository, patientService
        );
    }

    private OpDepartment opDept(String name, String doctors, Integer maxAge) {
        OpDepartment dept = new OpDepartment();
        dept.setName(name);
        dept.setDoctors(doctors);
        dept.setMaxAge(maxAge);
        dept.setActive(true);
        return dept;
    }

    @Test
    void seedsExactly100PatientsWithUniqueNamesWhenPoolIsEmpty() {
        when(poolRepository.findAll()).thenReturn(List.of());
        service.seedPoolIfEmpty();

        verify(poolRepository).saveAll(argThat(list -> {
            Set<String> names = new HashSet<>();
            int count = 0;
            for (BulkPatientPool p : list) {
                count++;
                names.add((p.getFirstName() + "|" + p.getLastName()).toLowerCase());
            }
            return count == 100 && names.size() == 100;
        }));
    }

    @Test
    void generatesUniqueNonDuplicatedPatientNamesAcrossNewOldAndSpecializations() {
        BulkPatientPool p1 = poolItem(1L, "Mr", "Aarav", "Sharma", "Male", 32);
        BulkPatientPool p2 = poolItem(2L, "Ms", "Priya", "Reddy", "Female", 27);
        BulkPatientPool p3 = poolItem(3L, "Mr", "Karthik", "Rao", "Male", 41);
        BulkPatientPool p4 = poolItem(4L, "Mrs", "Divya", "Nair", "Female", 36);

        when(poolRepository.findAll()).thenReturn(List.of(p1, p2, p3, p4));
        when(opDepartmentRepository.findByNameIgnoreCase("Cardiology"))
            .thenReturn(java.util.Optional.of(opDept("Cardiology", "Dr. Suresh Reddy, Dr. Meera Shah", null)));
        when(opDepartmentRepository.findByNameIgnoreCase("Orthopedics"))
            .thenReturn(java.util.Optional.of(opDept("Orthopedics", "Dr. Kiran Kumar, Dr. Divya", null)));

        AtomicLong pmrnSeq = new AtomicLong(1);
        AtomicLong opidSeq = new AtomicLong(1);
        when(patientService.generateNextPmrn(any())).thenAnswer(inv -> "PMRN-20261201000" + pmrnSeq.getAndIncrement());
        when(patientService.generateNextOpid(any())).thenAnswer(inv -> "OP-20261201000" + opidSeq.getAndIncrement());

        AtomicLong patientIdSeq = new AtomicLong(10);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(patientIdSeq.getAndIncrement());
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });

        AtomicLong consultIdSeq = new AtomicLong(100);
        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(consultIdSeq.getAndIncrement());
            c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        BulkGenerationRequest req = new BulkGenerationRequest(List.of(
            new BulkGenerationRequest.SpecializationCount("Cardiology", 1, 1, 1, 0),
            new BulkGenerationRequest.SpecializationCount("Orthopedics", 1, 0, 1, 1)
        ));

        BulkGenerationResponse res = service.generateBulkPatients(req);

        assertEquals(6, res.totalGenerated());
        assertEquals(3, res.totalNewGenerated());
        assertEquals(3, res.totalOldGenerated());
        assertEquals(4, res.totalMaleGenerated());
        assertEquals(2, res.totalFemaleGenerated());
        assertEquals(4L, res.generatedPatients().stream().filter(r -> "Male".equals(r.gender())).count());
        assertEquals(2L, res.generatedPatients().stream().filter(r -> "Female".equals(r.gender())).count());
        assertEquals("SYSTEM", res.dataSource());
        assertEquals(6, res.generatedPatients().size());
        assertTrue(res.generatedPatients().stream().allMatch(r -> "SYSTEM".equals(r.dataSource())));
        assertTrue(res.generatedPatients().stream().allMatch(r -> "General".equals(r.patientType())));
        assertTrue(res.generatedPatients().stream().allMatch(r -> "Free".equals(r.feeType())));

        Set<String> uniqueNames = new HashSet<>();
        for (ReportItemResponse r : res.generatedPatients()) {
            assertTrue(uniqueNames.add(r.patientName().toLowerCase()), "Duplicate patient name: " + r.patientName());
        }
        assertEquals(6, uniqueNames.size());
    }

    @Test
    void generatesPediatricsBulkPatientsWithAgeAtMost14() {
        BulkPatientPool adult1 = poolItem(1L, "Mr", "Aarav", "Sharma", "Male", 32);
        BulkPatientPool adult2 = poolItem(2L, "Ms", "Priya", "Reddy", "Female", 27);
        BulkPatientPool child1 = poolItem(3L, "Master", "Vivaan", "Rao", "Male", 9);

        when(poolRepository.findAll()).thenReturn(List.of(adult1, adult2, child1));
        when(opDepartmentRepository.findByNameIgnoreCase("Pediatrics"))
            .thenReturn(java.util.Optional.of(opDept("Pediatrics", "Dr. Lakshmi, Dr. Arun", 14)));

        AtomicLong pmrnSeq = new AtomicLong(1);
        AtomicLong opidSeq = new AtomicLong(1);
        when(patientService.generateNextPmrn(any())).thenAnswer(inv -> "PMRN-20261201000" + pmrnSeq.getAndIncrement());
        when(patientService.generateNextOpid(any())).thenAnswer(inv -> "OP-20261201000" + opidSeq.getAndIncrement());

        AtomicLong patientIdSeq = new AtomicLong(10);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(patientIdSeq.getAndIncrement());
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });

        AtomicLong consultIdSeq = new AtomicLong(100);
        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(consultIdSeq.getAndIncrement());
            c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        BulkGenerationRequest req = new BulkGenerationRequest(List.of(
            new BulkGenerationRequest.SpecializationCount("Pediatrics", 1, 1, 0, 1)
        ));

        BulkGenerationResponse res = service.generateBulkPatients(req);

        assertEquals(3, res.totalGenerated());
        assertEquals(1, res.totalMaleGenerated());
        assertEquals(2, res.totalFemaleGenerated());
        assertTrue(res.generatedPatients().stream().allMatch(r -> r.age() != null && r.age() <= 14));
    }

    @Test
    void rejectsAllZeroCounts() {
        BulkGenerationRequest req = new BulkGenerationRequest(List.of(
            new BulkGenerationRequest.SpecializationCount("Cardiology", 0, 0, 0, 0)
        ));
        assertThrows(ResponseStatusException.class, () -> service.generateBulkPatients(req));
    }

    @Test
    void generateUsesCustomRegistrationDateTimeWhenProvided() {
        OpDepartment card = new OpDepartment();
        card.setName("Cardiology");
        card.setDoctors("Dr. Suresh Reddy");
        card.setActive(true);
        when(opDepartmentRepository.findByNameIgnoreCase("Cardiology")).thenReturn(Optional.of(card));

        List<BulkPatientPool> pool = List.of(poolItem(1L, "Mr", "Arun", "Rao", "Male", 38));
        when(poolRepository.findAll()).thenReturn(pool);
        when(patientService.generateNextPmrn(any())).thenReturn("202612030001");
        when(patientService.generateNextOpid(any())).thenReturn("202612030001");
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(77L);
            return p;
        });
        when(consultationRepository.save(any(OpConsultation.class))).thenAnswer(inv -> {
            OpConsultation c = inv.getArgument(0);
            c.setId(88L);
            return c;
        });

        LocalDateTime customTime = LocalDateTime.of(2026, 12, 3, 14, 30);
        BulkGenerationRequest req = new BulkGenerationRequest(
            List.of(new BulkGenerationRequest.SpecializationCount("Cardiology", 1, 0, 0, 0)),
            customTime
        );

        BulkGenerationResponse res = service.generateBulkPatients(req);

        assertEquals(1, res.totalGenerated());
        assertEquals(customTime.toLocalDate(), res.generatedPatients().get(0).registrationDate());
        assertEquals(customTime, res.generatedPatients().get(0).createdAt());
    }

    @Test
    void rejectsFutureRegistrationDateTime() {
        BulkGenerationRequest req = new BulkGenerationRequest(
            List.of(new BulkGenerationRequest.SpecializationCount("Cardiology", 1, 0, 0, 0)),
            LocalDateTime.now().plusHours(2)
        );
        assertThrows(ResponseStatusException.class, () -> service.generateBulkPatients(req));
    }

    private BulkPatientPool poolItem(long id, String title, String first, String last, String gender, int age) {
        BulkPatientPool p = new BulkPatientPool();
        p.setId(id);
        p.setTitle(title);
        p.setFirstName(first);
        p.setLastName(last);
        p.setAge(age);
        p.setGender(gender);
        p.setDateOfBirth(LocalDate.now().minusYears(age));
        p.setMobileNumber("984800000" + id);
        p.setAddress("Madhapur");
        p.setCity("Hyderabad");
        p.setState("Telangana");
        p.setCountry("India");
        return p;
    }
}
