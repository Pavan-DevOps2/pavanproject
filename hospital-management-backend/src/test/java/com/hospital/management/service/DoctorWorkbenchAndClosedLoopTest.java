package com.hospital.management.service;

import com.hospital.management.dto.IpDietOrderRequest;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpRoundRequest;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.IpServiceOrderRequest;
import com.hospital.management.dto.IpServiceOrderResponse;
import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.dto.OpClinicalDtos.*;
import com.hospital.management.dto.Phase4Dtos.*;
import com.hospital.management.dto.RoundAcknowledgeRequest;
import com.hospital.management.dto.RoundWithOrdersRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietMealLog;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.IpSpecialistReferral;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingLineTracker;
import com.hospital.management.entity.NursingProgressNote;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.OpClinicalConsultation;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietMealLogRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.IpSpecialistReferralRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingLineTrackerRepository;
import com.hospital.management.repository.NursingProgressNoteRepository;
import com.hospital.management.repository.NursingShiftHandoverRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.repository.OpClinicalConsultationRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorWorkbenchAndClosedLoopTest {

    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpDailyRoundNoteRepository roundRepository;
    @Mock private IpDietOrderRepository dietOrderRepository;
    @Mock private IpDietMealLogRepository mealRepository;
    @Mock private IpServiceOrderRepository serviceOrderRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private ObjectProvider<IpBillingService> billingServiceProvider;
    @Mock private NursingCarePlanRepository carePlanRepository;
    @Mock private NursingCareTaskRepository careTaskRepository;
    @Mock private MedicationOrderRepository medicationOrderRepository;
    @Mock private MedicationAdministrationRepository marRepository;
    @Mock private NursingVitalsRecordRepository vitalsRepository;
    @Mock private NursingShiftHandoverRepository handoverRepository;
    @Mock private NursingProgressNoteRepository progressNoteRepository;
    @Mock private NursingLineTrackerRepository lineTrackerRepository;
    @Mock private IpDischargeSummaryRepository dischargeSummaryRepository;
    @Mock private IpChargeRepository chargeRepository;
    @Mock private IpFinalBillRepository finalBillRepository;
    @Mock private IpAdmissionService ipAdmissionService;
    @Mock private PatientRepository patientRepository;
    @Mock private IpSpecialistReferralRepository referralRepository;
    @Mock private OpConsultationRepository opConsultationRepository;
    @Mock private OpClinicalConsultationRepository opClinicalConsultationRepository;

    private IpClinicalService ipClinicalService;
    private NursingStationService nursingService;
    private IpDischargeSummaryService dischargeSummaryService;
    private DoctorWorkbenchService doctorWorkbenchService;
    private DoctorOpService doctorOpService;

    @BeforeEach
    void setUp() {
        ipClinicalService = new IpClinicalService(
            admissionRepository, roundRepository, dietOrderRepository, mealRepository,
            serviceOrderRepository, serviceMasterRepository, billingServiceProvider
        );
        dischargeSummaryService = new IpDischargeSummaryService(
            dischargeSummaryRepository, admissionRepository, chargeRepository, finalBillRepository, ipAdmissionService
        );
        dischargeSummaryService.setRoundRepository(roundRepository);
        dischargeSummaryService.setServiceOrderRepository(serviceOrderRepository);
        dischargeSummaryService.setMedicationOrderRepository(medicationOrderRepository);
        dischargeSummaryService.setDietOrderRepository(dietOrderRepository);

        nursingService = new NursingStationService(
            admissionRepository, dietOrderRepository, carePlanRepository, careTaskRepository,
            medicationOrderRepository, marRepository, vitalsRepository, handoverRepository
        );
        nursingService.setRoundRepository(roundRepository);
        nursingService.setServiceOrderRepository(serviceOrderRepository);
        nursingService.setProgressNoteRepository(progressNoteRepository);
        nursingService.setLineTrackerRepository(lineTrackerRepository);
        nursingService.setDischargeSummaryRepository(dischargeSummaryRepository);
        nursingService.setDischargeSummaryService(dischargeSummaryService);

        doctorWorkbenchService = new DoctorWorkbenchService(ipClinicalService, nursingService);
        doctorWorkbenchService.setAdmissionRepository(admissionRepository);
        doctorWorkbenchService.setRoundRepository(roundRepository);
        doctorWorkbenchService.setDietOrderRepository(dietOrderRepository);
        doctorWorkbenchService.setPatientRepository(patientRepository);
        doctorWorkbenchService.setReferralRepository(referralRepository);

        doctorOpService = new DoctorOpService(opConsultationRepository, opClinicalConsultationRepository);
    }

    private IpAdmission sampleAdmission() {
        Patient p = new Patient();
        p.setId(5L);
        p.setFirstName("Kiran");
        p.setLastName("Kumar");
        p.setPmrn("PMRN-202612100001");
        p.setAge(42);
        p.setGender("Male");

        IpAdmission a = new IpAdmission();
        a.setId(12L);
        a.setIpid("IP-202612100001");
        a.setPmrn("PMRN-202612100001");
        a.setOpid("OP-202612100001");
        a.setPatient(p);
        a.setStatus("ADMITTED");
        a.setWardName("GEN-WARD-1");
        a.setBedNumber("GW-02");
        a.setBedType("GENERAL BED");
        a.setSpecialization("General Medicine");
        a.setDoctor("Dr. Arjun Consultant");
        a.setProvisionalDiagnosis("Acute Febrile Illness");
        a.setAdmitDateTime(LocalDateTime.now().minusDays(2));
        return a;
    }

    @Test
    void saveRoundWithOrdersCreatesLinkedMedDietTaskAndService() {
        IpAdmission adm = sampleAdmission();
        when(admissionRepository.findByIpidWithPatient("IP-202612100001")).thenReturn(Optional.of(adm));
        when(roundRepository.findMaxRoundCodeByPrefix(any())).thenReturn(Optional.empty());
        when(roundRepository.existsByRoundCode(any())).thenReturn(false);
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> {
            IpDailyRoundNote r = inv.getArgument(0);
            r.setId(77L);
            return r;
        });
        when(medicationOrderRepository.findMaxOrderCodeByPrefix(any())).thenReturn(Optional.empty());
        when(medicationOrderRepository.existsByOrderCode(any())).thenReturn(false);
        when(medicationOrderRepository.save(any(MedicationOrder.class))).thenAnswer(inv -> {
            MedicationOrder mo = inv.getArgument(0);
            mo.setId(88L);
            return mo;
        });
        when(dietOrderRepository.findByIpAdmissionIdAndStatusIgnoreCase(12L, "ACTIVE")).thenReturn(List.of());
        when(dietOrderRepository.findMaxDietCodeByPrefix(any())).thenReturn(Optional.empty());
        when(dietOrderRepository.existsByDietCode(any())).thenReturn(false);
        when(dietOrderRepository.save(any(IpDietOrder.class))).thenAnswer(inv -> {
            IpDietOrder d = inv.getArgument(0);
            d.setId(99L);
            return d;
        });
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> {
            NursingCareTask t = inv.getArgument(0);
            t.setId(101L);
            return t;
        });
        when(serviceOrderRepository.findMaxOrderCodeByPrefix(any())).thenReturn(Optional.empty());
        when(serviceOrderRepository.existsByOrderCode(any())).thenReturn(false);
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> {
            IpServiceOrder s = inv.getArgument(0);
            s.setId(202L);
            return s;
        });

        var resp = doctorWorkbenchService.saveRoundWithOrders("IP-202612100001", new RoundWithOrdersRequest(
            null, "MORNING", "Dr. Arjun Consultant", "WATCH",
            "Fever spikes", "Temp 101F", "Dengue suspect", "Start IV fluids & paracetamol", null,
            List.of(new RoundWithOrdersRequest.MedOrderInput("Tab. Paracetamol", "650 mg", "ORAL", "TDS", null, null, null, "After food")),
            new RoundWithOrdersRequest.DietOrderInput("SOFT", false, "Avoid NSAIDs", 1800, "Encourage fluids"),
            List.of(new RoundWithOrdersRequest.TaskInput("VITALS", "Monitor 4h temp", "Notify if >102F", "URGENT", "ONCE", null)),
            List.of(new RoundWithOrdersRequest.ServiceOrderInput(null, "Nebulization", "Procedures", 1, "ROUTINE", false, "STAT neb"))
        ));

        assertEquals(77L, resp.round().id());
        assertTrue(resp.round().medications().contains("Tab. Paracetamol"));
        assertEquals(1, resp.medicationOrders().size());
        assertNotNull(resp.dietOrder());
        assertEquals(1, resp.nursingTasks().size());
        assertEquals(77L, resp.nursingTasks().get(0).sourceRoundId());
        assertEquals(1, resp.serviceOrders().size());
    }

    @Test
    void nurseAcknowledgesRoundWithLinkedTaskAndDietOrder() {
        IpAdmission adm = sampleAdmission();
        IpDailyRoundNote round = new IpDailyRoundNote();
        round.setId(55L);
        round.setRoundCode("RND-202612100001");
        round.setIpAdmission(adm);
        round.setIpid(adm.getIpid());
        round.setPmrn(adm.getPmrn());
        round.setDoctorName("Dr. Arjun Consultant");
        round.setSeverityFlag("CRITICAL");
        round.setPlanAndAdvice("Strict I/O charting & repeat CBC");
        round.setRoundDateTime(LocalDateTime.now());

        when(roundRepository.findById(55L)).thenReturn(Optional.of(round));
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(admissionRepository.findByIpidWithPatient(adm.getIpid())).thenReturn(Optional.of(adm));
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> {
            NursingCareTask t = inv.getArgument(0);
            t.setId(300L);
            return t;
        });

        var ackResp = nursingService.acknowledgeRound(55L, new RoundAcknowledgeRequest(
            "Noted by evening nurse", true, "DOCTOR_ORDER", "Repeat CBC & I/O", "Draw at 6PM", "STAT", null
        ));
        assertTrue(ackResp.round().nurseAcknowledged());
        assertNotNull(ackResp.createdTask());
        assertEquals(55L, ackResp.createdTask().sourceRoundId());

        IpDietOrder diet = new IpDietOrder();
        diet.setId(66L);
        diet.setDietCode("DT-202612100001");
        diet.setIpAdmission(adm);
        diet.setIpid(adm.getIpid());
        diet.setPmrn(adm.getPmrn());
        when(dietOrderRepository.findById(66L)).thenReturn(Optional.of(diet));
        when(dietOrderRepository.save(any(IpDietOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        IpDietOrderResponse dietAck = nursingService.acknowledgeDietOrder(66L);
        assertTrue(dietAck.nurseAcknowledged());
        assertNotNull(dietAck.acknowledgedAt());
    }

    @Test
    void phase4SafetyMewsLinesClearanceAutoDraftAndOpConsultationWork() {
        IpAdmission adm = sampleAdmission();
        when(admissionRepository.findByIpidWithPatient(adm.getIpid())).thenReturn(Optional.of(adm));
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));

        var updatedAdm = doctorWorkbenchService.updateSafetyProfile(adm.getIpid(), new SafetyProfileRequest(
            "Penicillin", "Peanuts", "HIGH", "DROPLET", "FULL"
        ));
        assertEquals("Penicillin", updatedAdm.drugAllergies());
        assertEquals("HIGH", updatedAdm.fallRiskLevel());
        assertEquals("DROPLET", updatedAdm.isolationPrecautions());

        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> {
            NursingVitalsRecord v = inv.getArgument(0);
            v.setId(10L);
            return v;
        });
        var vitals = nursingService.recordVitals(new NursingVitalsRequest(
            adm.getIpid(), null, "MORNING", new BigDecimal("102.2"), 122, 92, 60, 24, 91, 140, 4, 15, 500, 300, "Febrile"
        ));
        assertEquals("WARNING", vitals.alertFlag());
        assertNotNull(vitals.mewsScore());
        assertTrue(vitals.mewsScore() >= 5);

        when(lineTrackerRepository.save(any(NursingLineTracker.class))).thenAnswer(inv -> {
            NursingLineTracker l = inv.getArgument(0);
            l.setId(11L);
            return l;
        });
        var line = nursingService.createLine(new NursingLineRequest(
            adm.getIpid(), "IV_CANNULA", "Left forearm", "20G", LocalDateTime.now().minusHours(10), null, "Patent"
        ));
        assertNotNull(line.dueReplacementAt());
        assertEquals("ACTIVE", line.status());

        java.util.concurrent.atomic.AtomicReference<IpDischargeSummary> savedSummaryRef = new java.util.concurrent.atomic.AtomicReference<>();
        when(dischargeSummaryRepository.findByIpidWithAdmission(adm.getIpid()))
            .thenAnswer(inv -> Optional.ofNullable(savedSummaryRef.get()));
        when(dischargeSummaryRepository.findMaxSummaryCodeByPrefix(any())).thenReturn(Optional.empty());
        when(dischargeSummaryRepository.existsBySummaryCode(any())).thenReturn(false);
        when(dischargeSummaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> {
            IpDischargeSummary s = inv.getArgument(0);
            savedSummaryRef.set(s);
            return s;
        });
        when(chargeRepository.findActiveUnbilledByAdmissionId(adm.getId())).thenReturn(List.of());
        when(finalBillRepository.findByIpAdmissionIdOrderByIdDesc(adm.getId())).thenReturn(List.of());

        IpDischargeSummaryResponse cleared = nursingService.completeNursingDischargeClearance(
            adm.getIpid(), new NursingDischargeClearanceRequest(true, true, true, "All clear")
        );
        assertTrue(cleared.nursingCleared());

        when(roundRepository.search(adm.getIpid(), null)).thenReturn(List.of());
        when(serviceOrderRepository.search(adm.getIpid(), null, "COMPLETED")).thenReturn(List.of());
        when(medicationOrderRepository.search(adm.getIpid(), null, "ACTIVE")).thenReturn(List.of());
        when(dietOrderRepository.findByIpAdmissionIdAndStatusIgnoreCase(adm.getId(), "ACTIVE")).thenReturn(List.of());

        var autoDraft = dischargeSummaryService.buildAutoDraft(adm.getIpid());
        assertEquals("Acute Febrile Illness", autoDraft.get("finalDiagnosis"));

        when(mealRepository.findById(5L)).thenReturn(Optional.of(new IpDietMealLog() {{
            setId(5L);
            setIpid(adm.getIpid());
            setMealDate(LocalDate.now());
            setMealSlot("LUNCH");
            IpDietOrder d = new IpDietOrder();
            d.setId(1L);
            d.setDietCode("DT-1");
            d.setIpAdmission(adm);
            d.setNpo(false);
            d.setDietType("SOFT");
            setDietOrder(d);
        }}));
        when(mealRepository.save(any(IpDietMealLog.class))).thenAnswer(inv -> inv.getArgument(0));
        var meal = ipClinicalService.updateMealStatus(5L, "SERVED", "Ate well", "75", "No nausea");
        assertEquals("75", meal.intakePercent());

        OpConsultation opConsult = new OpConsultation();
        opConsult.setId(33L);
        opConsult.setOpid("OP-202612100001");
        opConsult.setPatient(adm.getPatient());
        opConsult.setDoctor("Dr. Arjun Consultant");
        opConsult.setSpecialization("General Medicine");
        opConsult.setUnitName("Unit 1");
        opConsult.setRegistrationDate(LocalDate.now());
        when(opConsultationRepository.findByOpidWithPatient("OP-202612100001")).thenReturn(Optional.of(opConsult));
        when(opClinicalConsultationRepository.findDetailedByOpid("OP-202612100001")).thenReturn(Optional.empty());
        when(opClinicalConsultationRepository.save(any(OpClinicalConsultation.class))).thenAnswer(inv -> {
            OpClinicalConsultation oc = inv.getArgument(0);
            oc.setId(44L);
            return oc;
        });

        var savedOp = doctorOpService.saveConsultation("OP-202612100001", new ConsultationSaveRequest(
            "Fever 3 days", "High grade fever", "None", "NKDA", 120, 80, 88, new BigDecimal("101.0"), 98,
            new BigDecimal("68.0"), new BigDecimal("170.0"), "Mild dehydration", "Viral Fever", "B34.9",
            "Rest and fluids", LocalDate.now().plusDays(3), true, "Admit to Gen Ward", null,
            List.of(new PrescriptionItemDto(null, null, "Tab. Paracetamol 650mg", "1 tab", "ORAL", "TDS", 3, 9, "After food"))
        ));
        assertTrue(savedOp.admissionAdvised());
        assertEquals(1, savedOp.prescriptions().size());
        assertEquals("IN_CONSULT", savedOp.consultationStatus());
    }
}
