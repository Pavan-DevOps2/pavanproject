package com.hospital.management.service;

import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.NursingCarePlanRequest;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.NursingCarePlan;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingShiftHandover;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingShiftHandoverRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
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
class NursingStationServiceTest {

    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpDietOrderRepository dietOrderRepository;
    @Mock private NursingCarePlanRepository carePlanRepository;
    @Mock private NursingCareTaskRepository careTaskRepository;
    @Mock private MedicationOrderRepository medicationOrderRepository;
    @Mock private MedicationAdministrationRepository marRepository;
    @Mock private NursingVitalsRecordRepository vitalsRepository;
    @Mock private NursingShiftHandoverRepository handoverRepository;

    private NursingStationService service;

    @BeforeEach
    void setUp() {
        service = new NursingStationService(
            admissionRepository,
            dietOrderRepository,
            carePlanRepository,
            careTaskRepository,
            medicationOrderRepository,
            marRepository,
            vitalsRepository,
            handoverRepository
        );
    }

    private IpAdmission sampleAdmission() {
        Patient p = new Patient();
        p.setId(2L);
        p.setFirstName("Meena");
        p.setLastName("Patel");
        p.setAge(48);
        p.setGender("Female");
        p.setPmrn("PMRN-202612050002");

        IpAdmission a = new IpAdmission();
        a.setId(25L);
        a.setIpid("IP-202612050002");
        a.setPmrn("PMRN-202612050002");
        a.setPatient(p);
        a.setStatus("ADMITTED");
        a.setWardName("GEN-WARD-1");
        a.setBedNumber("GEN-04");
        a.setBedType("GENERAL BED");
        a.setSpecialization("General Medicine");
        a.setDoctor("Dr. Arjun");
        a.setAdmitDateTime(LocalDateTime.now().minusDays(1));
        return a;
    }

    @Test
    void recordsCriticalVitalsGeneratesMarSlotsAndBuildsSbarHandover() {
        IpAdmission adm = sampleAdmission();
        when(admissionRepository.findByIpidWithPatient("IP-202612050002")).thenReturn(Optional.of(adm));
        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> {
            NursingVitalsRecord v = inv.getArgument(0);
            v.setId(1L);
            return v;
        });

        var vitals = service.recordVitals(new NursingVitalsRequest(
            "IP-202612050002", null, "MORNING",
            new BigDecimal("101.5"), 118, 130, 84, 22, 87, 150, 4, 15, 500, 350, "Low SpO2 alert"
        ));
        assertEquals("CRITICAL", vitals.alertFlag());

        when(carePlanRepository.findMaxPlanCodeByPrefix(any())).thenReturn(Optional.empty());
        when(carePlanRepository.existsByPlanCode(any())).thenReturn(false);
        when(carePlanRepository.save(any(NursingCarePlan.class))).thenAnswer(inv -> {
            NursingCarePlan p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });
        var plan = service.createCarePlan(new NursingCarePlanRequest(
            "IP-202612050002", "Impaired gas exchange", "Maintain SpO2 >= 95%", "Monitor SpO2 q2h", "HIGH", LocalDate.now().plusDays(2)
        ));
        assertTrue(plan.planCode().startsWith("NCP-"));

        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> {
            NursingCareTask t = inv.getArgument(0);
            t.setId(11L);
            return t;
        });
        var task = service.createTask(new NursingTaskRequest(
            "IP-202612050002", null, "ASSESSMENT", "Check SpO2 & O2 flow", null, "STAT", "Q4H", null, "nurse"
        ));
        assertEquals("PENDING", task.status());

        when(medicationOrderRepository.findMaxOrderCodeByPrefix(any())).thenReturn(Optional.empty());
        when(medicationOrderRepository.existsByOrderCode(any())).thenReturn(false);
        when(medicationOrderRepository.save(any(MedicationOrder.class))).thenAnswer(inv -> {
            MedicationOrder mo = inv.getArgument(0);
            mo.setId(30L);
            return mo;
        });
        when(marRepository.findByMedicationOrderIdAndScheduledDateAndScheduledTimeLabel(any(), any(), any()))
            .thenReturn(Optional.empty());
        when(marRepository.save(any(MedicationAdministration.class))).thenAnswer(inv -> inv.getArgument(0));

        var med = service.createMedicationOrder(new MedicationOrderRequest(
            "IP-202612050002", "Tab. Paracetamol", "500 mg", "ORAL", "BD", null, null, LocalDate.now(), null, "After food"
        ));
        assertEquals("08:00,20:00", med.scheduleTimes());
        verify(marRepository, times(2)).save(any(MedicationAdministration.class));

        when(handoverRepository.findByShiftDateAndShiftTypeIgnoreCaseAndWardNameIgnoreCase(LocalDate.now(), "MORNING", "GEN-WARD-1"))
            .thenReturn(Optional.empty());
        when(admissionRepository.search("", "ADMITTED")).thenReturn(List.of(adm));
        when(handoverRepository.findMaxHandoverCodeByPrefix(any())).thenReturn(Optional.empty());
        when(handoverRepository.existsByHandoverCode(any())).thenReturn(false);
        when(dietOrderRepository.findByIpAdmissionIdAndStatusIgnoreCase(25L, "ACTIVE")).thenReturn(List.of());
        when(careTaskRepository.findByIpAdmissionIdAndStatusIn(25L, List.of("PENDING", "IN_PROGRESS"))).thenReturn(List.of());
        when(marRepository.findScheduleForDate(LocalDate.now(), "IP-202612050002", "GEN-WARD-1")).thenReturn(List.of());
        when(handoverRepository.save(any(NursingShiftHandover.class))).thenAnswer(inv -> {
            NursingShiftHandover h = inv.getArgument(0);
            h.setId(50L);
            return h;
        });

        var handover = service.generateOrGetHandover(LocalDate.now(), "MORNING", "GEN-WARD-1");
        assertTrue(handover.handoverCode().startsWith("HND-"));
        assertEquals(1, handover.admittedCount());
        assertEquals(1, handover.items().size());
    }

    @Test
    void getDashboardIncludesTodayDischargeCensus() {
        IpAdmission adm = sampleAdmission();
        when(admissionRepository.search("", "ADMITTED")).thenReturn(List.of(adm));
        when(medicationOrderRepository.search(null, null, "ACTIVE")).thenReturn(List.of());
        when(careTaskRepository.search(null, null, "ALL")).thenReturn(List.of());
        when(marRepository.findScheduleForDate(LocalDate.now(), null, null)).thenReturn(List.of());
        when(dietOrderRepository.search(null, null, "ACTIVE")).thenReturn(List.of());
        when(vitalsRepository.search(null, null, "ALL")).thenReturn(List.of());
        LocalDate today = LocalDate.now();
        when(admissionRepository.countDischargedInRange(
            today.atStartOfDay(), today.plusDays(1).atStartOfDay(), null
        )).thenReturn(3L);

        var dash = service.getDashboard(null);

        assertEquals(1, dash.admittedCount());
        assertEquals(3L, dash.todayDischargedCount());
    }
}
