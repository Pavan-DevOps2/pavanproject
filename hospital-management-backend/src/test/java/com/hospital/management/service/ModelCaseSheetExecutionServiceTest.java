package com.hospital.management.service;

import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.ModelCaseDtos;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.BbBloodRequest;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.ModelCaseDayNote;
import com.hospital.management.entity.ModelCaseInvestigation;
import com.hospital.management.entity.ModelCaseTreatment;
import com.hospital.management.entity.NursingCarePlan;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAutoScheduleRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModelCaseSheetExecutionServiceTest {

    @Mock private ClinicalModelCaseSheetRepository caseSheetRepository;
    @Mock private ModelCaseSheetService caseSheetService;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpDailyRoundNoteRepository roundRepository;
    @Mock private IpDietOrderRepository dietRepository;
    @Mock private IpServiceOrderRepository serviceOrderRepository;
    @Mock private IpChargeRepository chargeRepository;
    @Mock private IpDischargeSummaryRepository dischargeSummaryRepository;
    @Mock private NursingCarePlanRepository carePlanRepository;
    @Mock private NursingCareTaskRepository careTaskRepository;
    @Mock private NursingVitalsRecordRepository vitalsRepository;
    @Mock private MedicationOrderRepository medicationOrderRepository;
    @Mock private MedicationAdministrationRepository marRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private LabOrderService labOrderService;
    @Mock private RadiologyOrderService radiologyOrderService;
    @Mock private BbBloodRequestRepository bloodRequestRepository;
    @Mock private IpAdmissionService ipAdmissionService;
    @Mock private IpAutoScheduleRepository autoScheduleRepository;

    private ModelCaseSheetExecutionService service;

    @BeforeEach
    void setUp() {
        service = new ModelCaseSheetExecutionService(
            caseSheetRepository,
            caseSheetService,
            admissionRepository,
            roundRepository,
            dietRepository,
            serviceOrderRepository,
            chargeRepository,
            dischargeSummaryRepository,
            carePlanRepository,
            careTaskRepository,
            vitalsRepository,
            medicationOrderRepository,
            marRepository,
            serviceMasterRepository,
            labOrderService,
            radiologyOrderService
        );
        service.setBloodRequestRepository(bloodRequestRepository);
        service.setIpAdmissionService(ipAdmissionService);
        service.setAutoScheduleRepository(autoScheduleRepository);
    }

    private ClinicalModelCaseSheet sampleCaseSheet() {
        ClinicalModelCaseSheet s = new ClinicalModelCaseSheet();
        s.setId(10L);
        s.setCaseSheetCode("CS-MED-001");
        s.setDiagnosisName("Acute Febrile Illness");
        s.setSpecialization("General Medicine");
        s.setMaleAllowed(true);
        s.setMaleMinAge(18);
        s.setMaleMaxAge(65);
        s.setFemaleAllowed(false);
        s.setFemaleMinAge(0);
        s.setFemaleMaxAge(0);
        s.setMinStayDays(2);
        s.setMaxStayDays(2);
        s.setDefaultDietType("SOFT");

        ModelCaseDayNote d1 = new ModelCaseDayNote();
        d1.setDayNumber(1);
        d1.setDoctorSubjective("High grade fever since 2 days");
        d1.setNursingShiftNote("Tepid sponging and vitals monitored");
        d1.setNursingTaskTitle("Admission assessment");
        s.setDayNotes(List.of(d1));

        ModelCaseInvestigation labInv = new ModelCaseInvestigation();
        labInv.setCategory("LAB");
        labInv.setLabTestId(101L);
        labInv.setDayNumber(1);
        labInv.setResultValuesJson("[{\"parameterId\":11,\"parameterName\":\"Platelet Count\",\"resultValue\":\"65000\",\"abnormalFlag\":\"LOW\",\"remarks\":\"Thrombocytopenia\"}]");
        labInv.setPathologistNote("Thrombocytopenia consistent with Dengue fever");

        ModelCaseInvestigation radInv = new ModelCaseInvestigation();
        radInv.setCategory("RADIOLOGY");
        radInv.setRadiologyStudyId(201L);
        radInv.setDayNumber(1);

        ModelCaseInvestigation bbInv = new ModelCaseInvestigation();
        bbInv.setCategory("BLOOD_CENTER");
        bbInv.setBloodComponentType("PLATELET_RDP");
        bbInv.setBloodGroup("O+");
        bbInv.setBloodUnits(2);
        bbInv.setDayNumber(1);
        s.setInvestigations(List.of(labInv, radInv, bbInv));

        ModelCaseTreatment med = new ModelCaseTreatment();
        med.setTreatmentType("MEDICATION");
        med.setDrugName("Paracetamol 500mg");
        med.setDose("500mg");
        med.setRoute("ORAL");
        med.setFrequency("BD");
        med.setScheduleTimes("08:00,20:00");
        med.setStartDay(1);
        med.setDurationDays(2);

        ModelCaseTreatment proc = new ModelCaseTreatment();
        proc.setTreatmentType("SERVICE_PROCEDURE");
        proc.setServiceNameSnapshot("IV Fluid Infusion");
        proc.setStartDay(1);
        proc.setDailyRepeat(true);
        proc.setQuantity(1);
        s.setTreatments(List.of(med, proc));

        return s;
    }

    private IpAdmission sampleSystemAdmission() {
        Patient p = new Patient();
        p.setId(5L);
        p.setPmrn("UHID-005");
        p.setFirstName("Ramesh");
        p.setAge(34);
        p.setGender("Male");

        IpAdmission a = new IpAdmission();
        a.setId(50L);
        a.setIpid("IP-20261209-0001");
        a.setPmrn("UHID-005");
        a.setPatient(p);
        a.setDataSource("SYSTEM");
        a.setStatus("ADMITTED");
        a.setSpecialization("General Medicine");
        a.setDoctor("Dr. Ramesh Kumar");
        a.setWardName("Male General Ward");
        a.setBedNumber("MG-01");
        a.setAdmitDateTime(LocalDateTime.now().minusDays(2));
        return a;
    }

    @Test
    void rejectsActualAdmissionsForModelCaseSheetExecution() {
        IpAdmission actual = sampleSystemAdmission();
        actual.setDataSource("ACTUAL");
        ClinicalModelCaseSheet sheet = sampleCaseSheet();

        ResponseStatusException ex = assertThrows(
            ResponseStatusException.class,
            () -> service.applyOnAdmission(actual, sheet)
        );
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void appliesAdmissionDayNotesInvestigationsTreatmentsAndDischargeForSystemPatient() {
        ClinicalModelCaseSheet sheet = sampleCaseSheet();
        IpAdmission adm = sampleSystemAdmission();

        when(caseSheetRepository.findById(10L)).thenReturn(Optional.of(sheet));
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(carePlanRepository.save(any(NursingCarePlan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dietRepository.save(any(IpDietOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(medicationOrderRepository.save(any(MedicationOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepository.save(any(IpCharge.class))).thenAnswer(inv -> {
            IpCharge c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });

        MedicationOrder activeMed = new MedicationOrder();
        activeMed.setId(77L);
        activeMed.setIpid(adm.getIpid());
        activeMed.setIpAdmission(adm);
        activeMed.setDose("500mg");
        activeMed.setScheduleTimes("08:00,20:00");
        activeMed.setStartDate(adm.getAdmitDateTime().toLocalDate().minusDays(1));
        activeMed.setEndDate(LocalDate.now().plusDays(2));
        when(medicationOrderRepository.search(adm.getIpid(), null, "ACTIVE")).thenReturn(List.of(activeMed));
        when(marRepository.findByMedicationOrderIdAndScheduledDateAndScheduledTimeLabel(any(), any(), any()))
            .thenReturn(Optional.empty());
        when(labOrderService.createAutoVerifiedFreeOrderWithOverrides(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(LabOrderResponse.class));
        when(radiologyOrderService.createAutoVerifiedFreeOrder(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(RadiologyDtos.OrderResponse.class));
        when(bloodRequestRepository.save(any(BbBloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dischargeSummaryRepository.findByIpidWithAdmission(adm.getIpid())).thenReturn(Optional.empty());
        when(dischargeSummaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> inv.getArgument(0));

        service.applyOnAdmission(adm, sheet);

        assertEquals(10L, adm.getModelCaseSheetId());
        assertEquals("Acute Febrile Illness", adm.getProvisionalDiagnosis());
        assertEquals(2, adm.getPlannedStayDays());
        assertEquals(1, adm.getLastCaseDayApplied());

        verify(labOrderService).createAutoVerifiedFreeOrderWithOverrides(
            eq("IP"), any(), isNull(), eq(adm), eq("Dr. Ramesh Kumar"),
            any(), eq("Lab Technician"), eq("Consultant Pathologist"), eq(List.of(101L)),
            argThat(map -> map != null && map.containsKey(101L)
                && "Thrombocytopenia consistent with Dengue fever".equals(map.get(101L).pathologistNote())
                && "65000".equals(map.get(101L).paramOverrides().get(0).resultValue())),
            any()
        );
        verify(radiologyOrderService).createAutoVerifiedFreeOrder(
            eq("IP"), any(), isNull(), eq(adm), eq("Dr. Ramesh Kumar"),
            any(), eq("Acute Febrile Illness"), eq("Radiology Technician"), eq("Consultant Radiologist"), eq("Consultant Radiologist"),
            eq(List.of(201L)), any()
        );
        verify(bloodRequestRepository).save(argThat(req ->
            "PLATELET_RDP".equals(req.getComponentRequired())
                && "O+".equals(req.getPatientBloodGroup())
                && Integer.valueOf(2).equals(req.getUnitsRequested())
                && "IP".equals(req.getPatientScope())
        ));
        verify(marRepository, times(2)).save(any(MedicationAdministration.class));
        verify(chargeRepository, atLeastOnce()).save(argThat(c -> BigDecimal.ZERO.compareTo(c.getNetAmount()) == 0));

        // Finalize discharge applies remaining day 2 and creates FINALIZED summary
        service.finalizeDischargeFromCaseSheet(adm);
        assertEquals(2, adm.getLastCaseDayApplied());
        verify(roundRepository, times(2)).save(any(IpDailyRoundNote.class));
        verify(dischargeSummaryRepository).save(argThat(ds ->
            "FINALIZED".equals(ds.getStatus())
                && ds.isNursingCleared()
                && ds.isBillingCleared()
                && ds.isPharmacyCleared()
        ));
    }

    @Test
    void listsEligibleSystemPatientsAndAssignsCaseSheetRunningTillDischarge() {
        ClinicalModelCaseSheet sheet = sampleCaseSheet();
        sheet.setActive(true);
        IpAdmission sysAdm = sampleSystemAdmission();
        sysAdm.setAdmitDateTime(LocalDateTime.now().minusDays(3));
        IpAdmission actualAdm = sampleSystemAdmission();
        actualAdm.setIpid("IP-ACTUAL-1");
        actualAdm.setDataSource("ACTUAL");

        when(caseSheetRepository.findById(10L)).thenReturn(Optional.of(sheet));
        when(caseSheetRepository.findAll()).thenReturn(List.of(sheet));
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of(sysAdm, actualAdm));
        when(caseSheetService.isEligibleFor(sheet, "Male", 34)).thenReturn(true);

        List<ModelCaseDtos.SystemPatientCandidateResponse> candidates = service.listSystemPatientsForCaseSheet(10L);
        assertEquals(1, candidates.size());
        assertEquals(sysAdm.getIpid(), candidates.get(0).ipid());
        assertTrue(candidates.get(0).eligible());

        when(admissionRepository.findByIpidWithPatient(sysAdm.getIpid())).thenReturn(Optional.of(sysAdm));
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(carePlanRepository.save(any(NursingCarePlan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dietRepository.save(any(IpDietOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(medicationOrderRepository.save(any(MedicationOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepository.save(any(IpCharge.class))).thenAnswer(inv -> {
            IpCharge c = inv.getArgument(0);
            c.setId(55L);
            return c;
        });
        when(labOrderService.createAutoVerifiedFreeOrderWithOverrides(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(LabOrderResponse.class));
        when(radiologyOrderService.createAutoVerifiedFreeOrder(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(RadiologyDtos.OrderResponse.class));
        when(bloodRequestRepository.save(any(BbBloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dischargeSummaryRepository.findByIpidWithAdmission(sysAdm.getIpid())).thenReturn(Optional.empty());
        when(dischargeSummaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> inv.getArgument(0));

        ModelCaseDtos.AssignSystemPatientsResponse res = service.assignCaseSheetToSystemPatients(
            10L, List.of(sysAdm.getIpid()), true
        );

        assertEquals(1, res.assignedCount());
        assertEquals(1, res.dischargedCount());
        assertEquals(10L, sysAdm.getModelCaseSheetId());
        assertEquals(2, sysAdm.getLastCaseDayApplied());
        verify(ipAdmissionService).discharge(sysAdm.getIpid(), "AVAILABLE");
    }

    @Test
    void scheduledProgressAutoDischargesExpiredCaseSheetWhenNoAutoScheduleIsActive() {
        ClinicalModelCaseSheet sheet = sampleCaseSheet();
        IpAdmission expired = sampleSystemAdmission();
        expired.setModelCaseSheetId(10L);
        expired.setPlannedStayDays(2);
        expired.setLastCaseDayApplied(1);
        expired.setAdmitDateTime(LocalDateTime.now().minusDays(3));
        expired.setExpectedDischargeAt(LocalDateTime.now().minusHours(1));

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of(expired));
        when(autoScheduleRepository.findByEnabledTrueOrderByIdAsc()).thenReturn(List.of());
        when(caseSheetRepository.findById(10L)).thenReturn(Optional.of(sheet));
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepository.save(any(IpCharge.class))).thenAnswer(inv -> {
            IpCharge c = inv.getArgument(0);
            c.setId(56L);
            return c;
        });
        when(dischargeSummaryRepository.findByIpidWithAdmission(expired.getIpid())).thenReturn(Optional.empty());
        when(dischargeSummaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> inv.getArgument(0));

        service.progressActiveSystemCaseSheetsScheduled();

        assertEquals(2, expired.getLastCaseDayApplied());
        verify(ipAdmissionService).discharge(expired.getIpid(), "AVAILABLE");
        verify(dischargeSummaryRepository).save(argThat(ds -> "FINALIZED".equals(ds.getStatus())));
    }

    @Test
    void recordsMorningAfternoonAndNightNotesForSameHospitalDay() {
        ClinicalModelCaseSheet sheet = sampleCaseSheet();
        ModelCaseDayNote morning = new ModelCaseDayNote();
        morning.setDayNumber(1);
        morning.setRoundType("MORNING");
        morning.setNursingShift("MORNING");
        morning.setDoctorSubjective("Morning fever check");
        morning.setNursingShiftNote("Morning vitals");
        morning.setNursingTaskTitle("Day 1 Morning Task");

        ModelCaseDayNote afternoon = new ModelCaseDayNote();
        afternoon.setDayNumber(1);
        afternoon.setRoundType("AFTERNOON");
        afternoon.setNursingShift("AFTERNOON");
        afternoon.setDoctorSubjective("Afternoon review");
        afternoon.setNursingShiftNote("Afternoon vitals");
        afternoon.setNursingTaskTitle("Day 1 Afternoon Task");

        ModelCaseDayNote night = new ModelCaseDayNote();
        night.setDayNumber(1);
        night.setRoundType("NIGHT");
        night.setNursingShift("NIGHT");
        night.setDoctorSubjective("Night check");
        night.setNursingShiftNote("Night vitals");
        night.setNursingTaskTitle("Day 1 Night Task");

        sheet.setDayNotes(List.of(morning, afternoon, night));
        IpAdmission adm = sampleSystemAdmission();

        when(caseSheetRepository.findById(10L)).thenReturn(Optional.of(sheet));
        when(admissionRepository.save(any(IpAdmission.class))).thenAnswer(inv -> inv.getArgument(0));
        when(carePlanRepository.save(any(NursingCarePlan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dietRepository.save(any(IpDietOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(medicationOrderRepository.save(any(MedicationOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(vitalsRepository.save(any(NursingVitalsRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(careTaskRepository.save(any(NursingCareTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepository.save(any(IpCharge.class))).thenAnswer(inv -> {
            IpCharge c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });
        when(medicationOrderRepository.search(adm.getIpid(), null, "ACTIVE")).thenReturn(List.of());
        when(labOrderService.createAutoVerifiedFreeOrderWithOverrides(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(LabOrderResponse.class));
        when(radiologyOrderService.createAutoVerifiedFreeOrder(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(mock(RadiologyDtos.OrderResponse.class));
        when(bloodRequestRepository.save(any(BbBloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        service.applyOnAdmission(adm, sheet);

        verify(roundRepository, times(3)).save(any(IpDailyRoundNote.class));
        verify(roundRepository).save(argThat(r -> "MORNING".equals(r.getRoundType())));
        verify(roundRepository).save(argThat(r -> "EVENING".equals(r.getRoundType())));
        verify(roundRepository).save(argThat(r -> "NIGHT".equals(r.getRoundType())));
        verify(vitalsRepository, times(3)).save(any(NursingVitalsRecord.class));
        verify(careTaskRepository, times(3)).save(any(NursingCareTask.class));
    }
}
