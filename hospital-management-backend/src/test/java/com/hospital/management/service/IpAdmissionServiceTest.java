package com.hospital.management.service;

import com.hospital.management.dto.IpAdmissionRequest;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpTransferRequest;
import com.hospital.management.dto.IpTransferResponse;
import com.hospital.management.dto.OpLookupResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpBedTransfer;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpBedTransferRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.WardBedRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpAdmissionServiceTest {

    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private WardBedRepository wardBedRepository;
    @Mock private IpWardRepository wardRepository;
    @Mock private IpBedTransferRepository transferRepository;
    @Mock private OpConsultationRepository consultationRepository;
    @Mock private PatientRepository patientRepository;

    private IpAdmissionService service;

    @BeforeEach
    void setUp() {
        service = new IpAdmissionService(
            admissionRepository, wardBedRepository, wardRepository, transferRepository, consultationRepository, patientRepository
        );
    }

    private OpConsultation sampleConsultation(int age) {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-202612010001");
        p.setOpid("OP-202612010001");
        p.setTitle("Mr");
        p.setFirstName("Rohan");
        p.setLastName("Sharma");
        p.setAge(age);
        p.setGender("Male");
        p.setMaritalStatus("Married");
        p.setAadharNumber("123456789012");
        p.setAbhaId("12-3456-7890-1234");
        p.setMlc(true);
        p.setMlcNumber("MLC-2026-01");
        p.setMobileNumber("9876543210");
        p.setAddress("Madhapur");
        p.setCity("Hyderabad");
        p.setState("Telangana");
        p.setCountry("India");

        OpConsultation c = new OpConsultation();
        c.setId(10L);
        c.setPatient(p);
        c.setOpid("OP-202612010001");
        c.setRegistrationDate(LocalDate.of(2026, 12, 1));
        c.setPatientType("General");
        c.setSpecialization("General Medicine");
        c.setDoctor("Dr. Ramesh Kumar");
        c.setUnitName("Unit 1");
        c.setFeeType("Cash");
        return c;
    }

    @Test
    void admitCreatesIpAdmissionAndMarksBedOccupied() {
        OpConsultation op = sampleConsultation(32);
        WardBed bed = new WardBed();
        bed.setId(5L);
        bed.setWardName("EMERGENCY-1");
        bed.setBedNumber("EME-01");
        bed.setBedType("GENERAL BED");
        bed.setStatus("AVAILABLE");

        when(consultationRepository.searchForIpLookup(eq("OP-202612010001"), any(Pageable.class))).thenReturn(List.of(op));
        when(admissionRepository.existsByPatientIdAndStatus(1L, "ADMITTED")).thenReturn(false);
        when(wardBedRepository.findByWardNameAndBedNumber("EMERGENCY-1", "EME-01")).thenReturn(Optional.of(bed));
        when(admissionRepository.findMaxIpidByPrefix(any())).thenReturn(Optional.empty());
        when(admissionRepository.existsByIpid(any())).thenReturn(false);
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> {
            IpAdmission a = inv.getArgument(0);
            a.setId(100L);
            a.setCreatedAt(LocalDateTime.now());
            return a;
        });

        IpAdmissionRequest req = new IpAdmissionRequest(
            "OP-202612010001", "PMRN-202612010001", null, "Unit 1",
            "General Medicine", null, "Dr. Ramesh Kumar", "General", "NORMAL", "CASH",
            "GENERAL BED", "EMERGENCY-1", "EME-01",
            null, "Suresh Sharma", "Brother", "Indian", "172", "70", "Married",
            "9876543210", "9876543211", "Madhapur", "Madhapur", "Hyderabad", "Telangana", "India", "Admitted",
            "123456789012", "12-3456-7890-1234", true, "MLC-2026-01"
        );

        IpAdmissionResponse res = service.admit(req);

        assertTrue(res.ipid().startsWith("IP-"));
        assertEquals("ADMITTED", res.status());
        assertEquals("EMERGENCY-1", res.wardName());
        assertEquals("EME-01", res.bedNumber());
        assertEquals("OCCUPIED", bed.getStatus());
        assertEquals(res.ipid(), bed.getCurrentIpid());
    }

    @Test
    void transferMovesPatientAndSwapsBedStatuses() {
        OpConsultation op = sampleConsultation(32);
        IpAdmission admission = new IpAdmission();
        admission.setId(100L);
        admission.setIpid("IP-202612010001");
        admission.setPatient(op.getPatient());
        admission.setOpid("OP-202612010001");
        admission.setPmrn("PMRN-202612010001");
        admission.setAdmitDateTime(LocalDateTime.now());
        admission.setStatus("ADMITTED");
        admission.setSpecialization("General Medicine");
        admission.setDoctor("Dr. Ramesh Kumar");
        admission.setPatientType("General");
        admission.setAdmissionType("NORMAL");
        admission.setBedType("GENERAL BED");
        admission.setWardName("EMERGENCY-1");
        admission.setBedNumber("EME-01");

        WardBed oldBed = new WardBed();
        oldBed.setWardName("EMERGENCY-1");
        oldBed.setBedNumber("EME-01");
        oldBed.setBedType("GENERAL BED");
        oldBed.setStatus("OCCUPIED");
        oldBed.setCurrentIpid("IP-202612010001");

        WardBed newBed = new WardBed();
        newBed.setWardName("MEDICAL ICU");
        newBed.setBedNumber("MICU-01");
        newBed.setBedType("ICU");
        newBed.setStatus("AVAILABLE");

        when(admissionRepository.findByIpidWithPatient("IP-202612010001")).thenReturn(Optional.of(admission));
        when(wardBedRepository.findByWardNameAndBedNumber("EMERGENCY-1", "EME-01")).thenReturn(Optional.of(oldBed));
        when(wardBedRepository.findByWardNameAndBedNumber("MEDICAL ICU", "MICU-01")).thenReturn(Optional.of(newBed));
        when(admissionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transferRepository.save(any(IpBedTransfer.class))).thenAnswer(inv -> {
            IpBedTransfer t = inv.getArgument(0);
            t.setId(50L);
            t.setTransferredAt(LocalDateTime.now());
            return t;
        });

        IpTransferRequest req = new IpTransferRequest(
            "IP-202612010001", "ICU", "ICU", "ICU Tariff", "MEDICAL ICU", "MICU-01"
        );

        IpTransferResponse res = service.transfer(req);

        assertEquals("AVAILABLE", oldBed.getStatus());
        assertNull(oldBed.getCurrentIpid());
        assertEquals("OCCUPIED", newBed.getStatus());
        assertEquals("IP-202612010001", newBed.getCurrentIpid());
        assertEquals("MEDICAL ICU", res.admission().wardName());
        assertEquals("MICU-01", res.admission().bedNumber());
    }

    @Test
    void admitRejectsOccupiedBed() {
        OpConsultation op = sampleConsultation(32);
        WardBed occupied = new WardBed();
        occupied.setWardName("EMERGENCY-1");
        occupied.setBedNumber("EME-01");
        occupied.setBedType("GENERAL BED");
        occupied.setStatus("OCCUPIED");

        when(consultationRepository.searchForIpLookup(eq("OP-202612010001"), any(Pageable.class))).thenReturn(List.of(op));
        when(admissionRepository.existsByPatientIdAndStatus(1L, "ADMITTED")).thenReturn(false);
        when(wardBedRepository.findByWardNameAndBedNumber("EMERGENCY-1", "EME-01")).thenReturn(Optional.of(occupied));

        IpAdmissionRequest req = new IpAdmissionRequest(
            "OP-202612010001", "PMRN-202612010001", null, "Unit 1",
            "General Medicine", null, "Dr. Ramesh Kumar", "General", "NORMAL", "CASH",
            "GENERAL BED", "EMERGENCY-1", "EME-01",
            null, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null,
            null, null, null, null
        );

        assertThrows(ResponseStatusException.class, () -> service.admit(req));
    }

    @Test
    void lookupOpIncludesOpEnteredMaritalStatus() {
        OpConsultation op = sampleConsultation(32);
        when(consultationRepository.searchForIpLookup(eq("OP-202612010001"), any(Pageable.class))).thenReturn(List.of(op));

        List<OpLookupResponse> results = service.lookupOp("OP-202612010001");

        assertEquals(1, results.size());
        assertEquals("Married", results.get(0).maritalStatus());
        assertEquals("123456789012", results.get(0).aadharNumber());
        assertEquals("12-3456-7890-1234", results.get(0).abhaId());
        assertEquals(true, results.get(0).mlc());
        assertEquals("MLC-2026-01", results.get(0).mlcNumber());
        assertEquals("9876543210", results.get(0).mobileNumber());
    }

    @Test
    void supportsCleaningAndMaintenanceBedStatuses() {
        WardBed bed = new WardBed();
        bed.setId(9L);
        bed.setWardName("SURGICAL WARD");
        bed.setBedNumber("SURG-05");
        bed.setBedType("GENERAL BED");
        bed.setStatus("TO_BE_AVAILABLE");

        when(wardBedRepository.findById(9L)).thenReturn(Optional.of(bed));
        when(wardBedRepository.save(any(WardBed.class))).thenAnswer(inv -> inv.getArgument(0));

        var cleaning = service.updateBedStatus(9L, "cleaning");
        assertEquals("CLEANING", cleaning.status());

        var maintenance = service.updateBedStatus(9L, "MAINTENANCE");
        assertEquals("MAINTENANCE", maintenance.status());

        var available = service.updateBedStatus(9L, "AVAILABLE");
        assertEquals("AVAILABLE", available.status());

        assertThrows(ResponseStatusException.class, () -> service.updateBedStatus(9L, "INVALID_STATUS"));
    }

    @Test
    void getBedStatusIncludesWardSpecialization() {
        IpWard medWard = new IpWard();
        medWard.setWardName("MED-WARD-1");
        medWard.setDepartmentName("General Medicine");

        WardBed b = new WardBed();
        b.setId(1L);
        b.setWardName("MED-WARD-1");
        b.setBedNumber("MW-01");
        b.setBedType("GENERAL BED");
        b.setStatus("AVAILABLE");

        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(medWard));
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(List.of(b));
        when(admissionRepository.search("", "ADMITTED")).thenReturn(List.of());

        var status = service.getBedStatus(null, null, null);
        assertEquals(1, status.wards().size());
        assertEquals("MED-WARD-1", status.wards().get(0).wardName());
        assertEquals("General Medicine", status.wards().get(0).specialization());
    }

    @Test
    void generatesIpidInShortDateThreeDigitSerialFormat() {
        LocalDate date = LocalDate.of(2026, 12, 5);
        when(admissionRepository.findMaxIpidByPrefix("IP-261205"))
            .thenReturn(Optional.empty())
            .thenReturn(Optional.of("IP-261205001"));
        when(admissionRepository.existsByIpid(any())).thenReturn(false);

        assertEquals("IP-261205001", service.generateNextIpid(date));
        assertEquals("IP-261205002", service.generateNextIpid(date));
    }
}
