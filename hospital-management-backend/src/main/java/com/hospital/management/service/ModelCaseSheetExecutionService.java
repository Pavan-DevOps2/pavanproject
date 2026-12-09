package com.hospital.management.service;

import com.hospital.management.dto.ModelCaseDtos;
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
import com.hospital.management.entity.ServiceMaster;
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
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

@Service
public class ModelCaseSheetExecutionService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_DIETS = Set.of(
        "NORMAL", "SOFT", "LIQUID", "DIABETIC", "RENAL", "LOW_SALT", "HIGH_PROTEIN", "NPO", "RT_FEED"
    );

    private final ClinicalModelCaseSheetRepository caseSheetRepository;
    private final ModelCaseSheetService caseSheetService;
    private final IpAdmissionRepository admissionRepository;
    private final IpDailyRoundNoteRepository roundRepository;
    private final IpDietOrderRepository dietRepository;
    private final IpServiceOrderRepository serviceOrderRepository;
    private final IpChargeRepository chargeRepository;
    private final IpDischargeSummaryRepository dischargeSummaryRepository;
    private final NursingCarePlanRepository carePlanRepository;
    private final NursingCareTaskRepository careTaskRepository;
    private final NursingVitalsRecordRepository vitalsRepository;
    private final MedicationOrderRepository medicationOrderRepository;
    private final MedicationAdministrationRepository marRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final LabOrderService labOrderService;
    private final RadiologyOrderService radiologyOrderService;
    private BbBloodRequestRepository bloodRequestRepository;
    private IpAdmissionService ipAdmissionService;
    private IpAutoScheduleRepository autoScheduleRepository;

    public ModelCaseSheetExecutionService(
        ClinicalModelCaseSheetRepository caseSheetRepository,
        ModelCaseSheetService caseSheetService,
        IpAdmissionRepository admissionRepository,
        IpDailyRoundNoteRepository roundRepository,
        IpDietOrderRepository dietRepository,
        IpServiceOrderRepository serviceOrderRepository,
        IpChargeRepository chargeRepository,
        IpDischargeSummaryRepository dischargeSummaryRepository,
        NursingCarePlanRepository carePlanRepository,
        NursingCareTaskRepository careTaskRepository,
        NursingVitalsRecordRepository vitalsRepository,
        MedicationOrderRepository medicationOrderRepository,
        MedicationAdministrationRepository marRepository,
        ServiceMasterRepository serviceMasterRepository,
        LabOrderService labOrderService,
        RadiologyOrderService radiologyOrderService
    ) {
        this.caseSheetRepository = caseSheetRepository;
        this.caseSheetService = caseSheetService;
        this.admissionRepository = admissionRepository;
        this.roundRepository = roundRepository;
        this.dietRepository = dietRepository;
        this.serviceOrderRepository = serviceOrderRepository;
        this.chargeRepository = chargeRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.carePlanRepository = carePlanRepository;
        this.careTaskRepository = careTaskRepository;
        this.vitalsRepository = vitalsRepository;
        this.medicationOrderRepository = medicationOrderRepository;
        this.marRepository = marRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.labOrderService = labOrderService;
        this.radiologyOrderService = radiologyOrderService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBloodRequestRepository(BbBloodRequestRepository bloodRequestRepository) {
        this.bloodRequestRepository = bloodRequestRepository;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setIpAdmissionService(IpAdmissionService ipAdmissionService) {
        this.ipAdmissionService = ipAdmissionService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAutoScheduleRepository(IpAutoScheduleRepository autoScheduleRepository) {
        this.autoScheduleRepository = autoScheduleRepository;
    }

    @Transactional(readOnly = true)
    public Optional<ClinicalModelCaseSheet> findMatchingCaseSheet(String specialization, String gender, Integer age) {
        if (specialization == null || specialization.isBlank()) {
            return Optional.empty();
        }
        List<ClinicalModelCaseSheet> candidates = caseSheetRepository
            .findBySpecializationIgnoreCaseAndActiveTrueOrderByIdAsc(specialization.trim())
            .stream()
            .filter(s -> caseSheetService.isEligibleFor(s, gender, age))
            .toList();
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        int idx = ThreadLocalRandom.current().nextInt(candidates.size());
        return Optional.of(candidates.get(idx));
    }

    @Transactional(readOnly = true)
    public List<ModelCaseDtos.SystemPatientCandidateResponse> listSystemPatientsForCaseSheet(Long caseSheetId) {
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(caseSheetId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found"));

        Map<Long, ClinicalModelCaseSheet> sheetsById = new HashMap<>();
        for (ClinicalModelCaseSheet cs : caseSheetRepository.findAll()) {
            sheetsById.put(cs.getId(), cs);
        }

        return admissionRepository.findByStatus("ADMITTED").stream()
            .filter(a -> "SYSTEM".equalsIgnoreCase(a.getDataSource()))
            .sorted(Comparator.comparing(IpAdmission::getAdmitDateTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(a -> {
                Patient p = a.getPatient();
                String gender = p != null ? p.getGender() : null;
                Integer age = p != null ? p.getAge() : null;
                String pName = p != null
                    ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim()
                    : a.getPmrn();

                boolean deptMatch = sheet.getSpecialization() != null
                    && sheet.getSpecialization().equalsIgnoreCase(a.getSpecialization() != null ? a.getSpecialization().trim() : "");
                boolean demoMatch = caseSheetService.isEligibleFor(sheet, gender, age);
                boolean eligible = deptMatch && demoMatch;
                String reason = !deptMatch
                    ? "Department differs (" + (a.getSpecialization() != null ? a.getSpecialization() : "-") + ")"
                    : (!demoMatch ? "Age/Gender outside case sheet rule" : "Eligible match");

                ClinicalModelCaseSheet currentSheet = a.getModelCaseSheetId() != null
                    ? sheetsById.get(a.getModelCaseSheetId())
                    : null;

                return new ModelCaseDtos.SystemPatientCandidateResponse(
                    a.getId(),
                    a.getIpid(),
                    a.getPmrn(),
                    pName,
                    age,
                    gender,
                    a.getSpecialization(),
                    a.getWardName(),
                    a.getBedNumber(),
                    a.getDoctor(),
                    a.getAdmitDateTime(),
                    a.getModelCaseSheetId(),
                    currentSheet != null ? currentSheet.getCaseSheetCode() : null,
                    currentSheet != null ? currentSheet.getDiagnosisName() : a.getProvisionalDiagnosis(),
                    a.getPlannedStayDays(),
                    a.getLastCaseDayApplied(),
                    a.getExpectedDischargeAt(),
                    eligible,
                    reason
                );
            })
            .sorted(Comparator.comparing(ModelCaseDtos.SystemPatientCandidateResponse::eligible).reversed())
            .toList();
    }

    @Transactional
    public synchronized ModelCaseDtos.AssignSystemPatientsResponse assignCaseSheetToSystemPatients(
        Long caseSheetId,
        List<String> ipids,
        boolean runTillDischargeNow
    ) {
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(caseSheetId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found"));
        if (!sheet.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enable this Model Case Sheet before assigning to patients");
        }

        Set<String> cleanIpids = new LinkedHashSet<>();
        if (ipids != null) {
            for (String raw : ipids) {
                String t = trimToNull(raw);
                if (t != null) cleanIpids.add(t);
            }
        }
        if (cleanIpids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one SYSTEM IP patient");
        }

        LocalDateTime now = LocalDateTime.now();
        List<String> assigned = new ArrayList<>();
        List<String> discharged = new ArrayList<>();

        for (String ipid : cleanIpids) {
            IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
            requireSystemAdmission(adm);
            if (!"ADMITTED".equalsIgnoreCase(adm.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP admission " + ipid + " is already " + adm.getStatus());
            }

            applyOnAdmission(adm, sheet);
            syncElapsedDays(adm, now);
            assigned.add(adm.getIpid());

            boolean dueNow = adm.getExpectedDischargeAt() != null && !now.isBefore(adm.getExpectedDischargeAt());
            if (runTillDischargeNow || dueNow) {
                finalizeDischargeFromCaseSheet(adm);
                if (ipAdmissionService != null) {
                    ipAdmissionService.discharge(adm.getIpid(), "AVAILABLE");
                }
                discharged.add(adm.getIpid());
            }
        }

        return new ModelCaseDtos.AssignSystemPatientsResponse(
            sheet.getId(),
            sheet.getCaseSheetCode(),
            sheet.getDiagnosisName(),
            assigned.size(),
            discharged.size(),
            assigned,
            discharged
        );
    }

    @Transactional
    public synchronized ModelCaseDtos.AssignSystemPatientsResponse runPatientTillDischargeNow(String ipid) {
        String clean = trimToNull(ipid);
        if (clean == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID is required");
        }
        IpAdmission adm = admissionRepository.findByIpidWithPatient(clean)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + clean));
        requireSystemAdmission(adm);
        if (!"ADMITTED".equalsIgnoreCase(adm.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP admission " + clean + " is already " + adm.getStatus());
        }
        if (adm.getModelCaseSheetId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No Model Case Sheet assigned to " + clean);
        }
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(adm.getModelCaseSheetId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assigned Model Case Sheet not found"));

        finalizeDischargeFromCaseSheet(adm);
        if (ipAdmissionService != null) {
            ipAdmissionService.discharge(adm.getIpid(), "AVAILABLE");
        }
        return new ModelCaseDtos.AssignSystemPatientsResponse(
            sheet.getId(),
            sheet.getCaseSheetCode(),
            sheet.getDiagnosisName(),
            1,
            1,
            List.of(adm.getIpid()),
            List.of(adm.getIpid())
        );
    }

    @Scheduled(fixedDelay = 60000L)
    @Transactional
    public synchronized void progressActiveSystemCaseSheetsScheduled() {
        LocalDateTime now = LocalDateTime.now();
        List<IpAdmission> activeSystem = admissionRepository.findByStatus("ADMITTED").stream()
            .filter(a -> "SYSTEM".equalsIgnoreCase(a.getDataSource()))
            .filter(a -> a.getModelCaseSheetId() != null)
            .toList();
        if (activeSystem.isEmpty()) return;

        boolean hasActiveAutoSchedule = autoScheduleRepository != null
            && !autoScheduleRepository.findByEnabledTrueOrderByIdAsc().isEmpty();

        for (IpAdmission adm : activeSystem) {
            syncElapsedDays(adm, now);
            if (!hasActiveAutoSchedule
                && adm.getExpectedDischargeAt() != null
                && !now.isBefore(adm.getExpectedDischargeAt())) {
                finalizeDischargeFromCaseSheet(adm);
                if (ipAdmissionService != null) {
                    ipAdmissionService.discharge(adm.getIpid(), "AVAILABLE");
                }
            }
        }
    }

    @Transactional
    public synchronized void applyOnAdmission(IpAdmission admission, ClinicalModelCaseSheet sheet) {
        requireSystemAdmission(admission);
        if (sheet == null) return;

        if (admission.getModelCaseSheetId() != null) {
            for (NursingCarePlan oldPlan : carePlanRepository.search(admission.getIpid(), null, "ACTIVE")) {
                oldPlan.setStatus("REPLACED");
                carePlanRepository.save(oldPlan);
            }
            for (IpDietOrder oldDiet : dietRepository.findByIpAdmissionIdAndStatusIgnoreCase(admission.getId(), "ACTIVE")) {
                oldDiet.setStatus("STOPPED");
                oldDiet.setEndDateTime(LocalDateTime.now());
                dietRepository.save(oldDiet);
            }
            for (MedicationOrder oldMed : medicationOrderRepository.search(admission.getIpid(), null, "ACTIVE")) {
                oldMed.setStatus("STOPPED");
                medicationOrderRepository.save(oldMed);
            }
        }

        Random rng = ThreadLocalRandom.current();
        int minDays = Math.max(1, sheet.getMinStayDays() != null ? sheet.getMinStayDays() : 2);
        int maxDays = Math.max(minDays, sheet.getMaxStayDays() != null ? sheet.getMaxStayDays() : minDays);
        int plannedDays = minDays == maxDays ? minDays : rng.nextInt(minDays, maxDays + 1);

        LocalDateTime admitDt = admission.getAdmitDateTime() != null ? admission.getAdmitDateTime() : LocalDateTime.now();
        admission.setModelCaseSheetId(sheet.getId());
        admission.setProvisionalDiagnosis(sheet.getDiagnosisName());
        admission.setPlannedStayDays(plannedDays);
        admission.setExpectedDischargeAt(admitDt.plusDays(plannedDays));
        admission.setLastCaseDayApplied(0);
        if (sheet.getAdmissionType() != null && !sheet.getAdmissionType().isBlank()) {
            admission.setAdmissionType(sheet.getAdmissionType());
        }
        admission = admissionRepository.save(admission);

        // 1. Nursing Care Plan
        NursingCarePlan plan = new NursingCarePlan();
        plan.setPlanCode(nextCode("NCP-", carePlanRepository.findMaxPlanCodeByPrefix("NCP-" + admitDt.toLocalDate().format(DATE)), carePlanRepository::existsByPlanCode, admitDt.toLocalDate()));
        plan.setIpAdmission(admission);
        plan.setIpid(admission.getIpid());
        plan.setPmrn(admission.getPmrn());
        plan.setNursingDiagnosis(
            trimToNull(sheet.getNursingDiagnosis()) != null
                ? sheet.getNursingDiagnosis()
                : "Inpatient nursing care for " + sheet.getDiagnosisName()
        );
        plan.setExpectedGoal(
            trimToNull(sheet.getNursingExpectedGoal()) != null
                ? sheet.getNursingExpectedGoal()
                : "Symptom resolution, stable vitals, and safe recovery within " + plannedDays + " days"
        );
        plan.setInterventions(
            trimToNull(sheet.getNursingInterventions()) != null
                ? sheet.getNursingInterventions()
                : "Monitor vitals q8h, administer prescribed medications on time, monitor intake/output, assist with ADLs."
        );
        plan.setPriority("ROUTINE");
        plan.setTargetDate(admitDt.toLocalDate().plusDays(plannedDays));
        plan.setStatus("ACTIVE");
        plan.setCreatedByNurse("Staff Nurse");
        carePlanRepository.save(plan);

        // 2. Diet Order
        String dietType = trimToNull(sheet.getDefaultDietType());
        String resolvedDiet = dietType != null && VALID_DIETS.contains(dietType.toUpperCase(Locale.ROOT))
            ? dietType.toUpperCase(Locale.ROOT)
            : "NORMAL";
        IpDietOrder diet = new IpDietOrder();
        diet.setDietCode(nextCode("DT-", dietRepository.findMaxDietCodeByPrefix("DT-" + admitDt.toLocalDate().format(DATE)), dietRepository::existsByDietCode, admitDt.toLocalDate()));
        diet.setIpAdmission(admission);
        diet.setIpid(admission.getIpid());
        diet.setPmrn(admission.getPmrn());
        diet.setDietType(resolvedDiet);
        diet.setNpo("NPO".equals(resolvedDiet));
        diet.setOrderedBy(admission.getDoctor());
        diet.setStartDateTime(admitDt);
        diet.setStatus("ACTIVE");
        diet.setInstructions("Model Case Sheet protocol diet for " + sheet.getDiagnosisName());
        dietRepository.save(diet);

        // 3. Medication Orders (durationDays bound by plannedDays)
        LocalDate admitDate = admitDt.toLocalDate();
        for (ModelCaseTreatment tr : sheet.getTreatments()) {
            if (!"MEDICATION".equalsIgnoreCase(tr.getTreatmentType())) continue;
            LocalDate startDate = admitDate.plusDays(Math.max(0, tr.getStartDay() - 1));
            int dur = Math.max(1, Math.min(plannedDays, tr.getDurationDays()));
            MedicationOrder mo = new MedicationOrder();
            mo.setOrderCode(nextCode("MED-", medicationOrderRepository.findMaxOrderCodeByPrefix("MED-" + startDate.format(DATE)), medicationOrderRepository::existsByOrderCode, startDate));
            mo.setIpAdmission(admission);
            mo.setIpid(admission.getIpid());
            mo.setPmrn(admission.getPmrn());
            mo.setDrugName(tr.getDrugName());
            mo.setDose(trimToNull(tr.getDose()) != null ? tr.getDose() : "1 Tab");
            mo.setRoute(trimToNull(tr.getRoute()) != null ? tr.getRoute().toUpperCase(Locale.ROOT) : "ORAL");
            String freq = trimToNull(tr.getFrequency()) != null ? tr.getFrequency().toUpperCase(Locale.ROOT) : "BD";
            mo.setFrequency(freq);
            mo.setScheduleTimes(trimToNull(tr.getScheduleTimes()) != null ? tr.getScheduleTimes() : defaultScheduleTimes(freq));
            mo.setOrderedByDoctor(admission.getDoctor());
            mo.setStartDate(startDate);
            mo.setEndDate(startDate.plusDays(dur - 1L));
            mo.setInstructions(tr.getInstructions());
            mo.setStatus("ACTIVE");
            medicationOrderRepository.save(mo);
        }

        // Apply Day 1 immediately
        recordHospitalDayProgress(admission, 1);
    }

    @Transactional
    public synchronized void recordHospitalDayProgress(IpAdmission admission, int dayNumber) {
        requireSystemAdmission(admission);
        if (dayNumber < 1 || admission.getModelCaseSheetId() == null) return;
        if (admission.getLastCaseDayApplied() != null && admission.getLastCaseDayApplied() >= dayNumber) {
            return;
        }

        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(admission.getModelCaseSheetId()).orElse(null);
        if (sheet == null) return;

        LocalDateTime admitDt = admission.getAdmitDateTime() != null ? admission.getAdmitDateTime() : LocalDateTime.now();
        LocalDateTime rawEventTime = admitDt.plusDays(dayNumber - 1L);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime eventTime = rawEventTime.isAfter(now) ? now : rawEventTime;
        LocalDate eventDate = eventTime.toLocalDate();

        List<ModelCaseDayNote> dayTemplates = sheet.getDayNotes().stream()
            .filter(d -> d.getDayNumber() == dayNumber)
            .toList();
        if (dayTemplates.isEmpty()) {
            dayTemplates = Collections.singletonList(null);
        }

        NursingCarePlan activePlan = carePlanRepository.search(admission.getIpid(), null, "ACTIVE").stream()
            .findFirst()
            .orElse(null);
        Set<String> usedRoundCodes = new HashSet<>();

        for (ModelCaseDayNote dayTemplate : dayTemplates) {
            String resolvedRoundType = normalizeRoundType(dayTemplate != null ? dayTemplate.getRoundType() : null);
            String resolvedShift = normalizeShift(dayTemplate != null ? dayTemplate.getNursingShift() : null, resolvedRoundType);
            LocalDateTime shiftTime = dayTemplates.size() == 1 && dayTemplate == null
                ? eventTime
                : resolveShiftTime(eventDate, dayTemplate != null ? dayTemplate.getRoundType() : resolvedRoundType, admitDt, eventTime, now);

            // 1. Doctor Daily Round Note
            IpDailyRoundNote round = new IpDailyRoundNote();
            String roundCode = nextCode(
                "RND-",
                roundRepository.findMaxRoundCodeByPrefix("RND-" + eventDate.format(DATE)),
                code -> usedRoundCodes.contains(code) || roundRepository.existsByRoundCode(code),
                eventDate
            );
            usedRoundCodes.add(roundCode);
            round.setRoundCode(roundCode);
            round.setIpAdmission(admission);
            round.setIpid(admission.getIpid());
            round.setPmrn(admission.getPmrn());
            round.setRoundDateTime(shiftTime);
            round.setRoundType(resolvedRoundType);
            round.setDoctorName(admission.getDoctor());
            round.setSeverityFlag(dayTemplate != null && trimToNull(dayTemplate.getSeverityFlag()) != null ? dayTemplate.getSeverityFlag() : "STABLE");
            round.setSubjectiveFindings(
                dayTemplate != null && trimToNull(dayTemplate.getDoctorSubjective()) != null
                    ? dayTemplate.getDoctorSubjective()
                    : "Day " + dayNumber + " review: patient comfortable, symptoms improving."
            );
            round.setObjectiveFindings(
                dayTemplate != null && trimToNull(dayTemplate.getDoctorObjective()) != null
                    ? dayTemplate.getDoctorObjective()
                    : "Vitals stable. Systemic examination satisfactory."
            );
            round.setAssessment(
                dayTemplate != null && trimToNull(dayTemplate.getDoctorAssessment()) != null
                    ? dayTemplate.getDoctorAssessment()
                    : sheet.getDiagnosisName() + " - responding well to inpatient therapy (Day " + dayNumber + ")."
            );
            round.setPlanAndAdvice(
                dayTemplate != null && trimToNull(dayTemplate.getDoctorPlanAndAdvice()) != null
                    ? dayTemplate.getDoctorPlanAndAdvice()
                    : "Continue current treatment plan, supportive care, and monitoring."
            );
            round.setMedications(dayTemplate != null ? dayTemplate.getDoctorMedicationsSummary() : null);
            round.setCreatedAt(shiftTime);
            roundRepository.save(round);

            // 2. Nursing Vitals & Shift Note
            NursingVitalsRecord vitals = buildVitalsRecord(admission, sheet, dayTemplate, resolvedShift, dayNumber, shiftTime);
            vitalsRepository.save(vitals);

            // 3. Nursing Care Task
            NursingCareTask task = new NursingCareTask();
            task.setCarePlan(activePlan);
            task.setIpAdmission(admission);
            task.setIpid(admission.getIpid());
            task.setTaskCategory(dayTemplate != null && trimToNull(dayTemplate.getNursingTaskCategory()) != null ? dayTemplate.getNursingTaskCategory() : "CARE");
            task.setTitle(
                dayTemplate != null && trimToNull(dayTemplate.getNursingTaskTitle()) != null
                    ? dayTemplate.getNursingTaskTitle()
                    : "Day " + dayNumber + " Ward Care & Medication Charting"
            );
            task.setInstructions(dayTemplate != null ? dayTemplate.getNursingTaskInstructions() : "Routine inpatient nursing protocol");
            task.setPriority("ROUTINE");
            task.setFrequency("ONCE");
            task.setDueAt(shiftTime);
            task.setStatus("COMPLETED");
            task.setAssignedNurse("Staff Nurse");
            task.setCompletedBy("Staff Nurse");
            task.setCompletedAt(shiftTime);
            task.setCompletionNotes(
                dayTemplate != null && trimToNull(dayTemplate.getNursingShiftNote()) != null
                    ? dayTemplate.getNursingShiftNote()
                    : "Day " + dayNumber + " nursing care completed as per protocol."
            );
            task.setCreatedAt(shiftTime);
            careTaskRepository.save(task);
        }

        // 4. Medication MAR Logs (GIVEN) for active orders covering eventDate
        List<MedicationOrder> medOrders = medicationOrderRepository.search(admission.getIpid(), null, "ACTIVE");
        for (MedicationOrder mo : medOrders) {
            if (mo.getStartDate() != null && eventDate.isBefore(mo.getStartDate())) continue;
            if (mo.getEndDate() != null && eventDate.isAfter(mo.getEndDate())) continue;
            String[] slots = (mo.getScheduleTimes() != null ? mo.getScheduleTimes() : "08:00").split(",");
            for (String rawSlot : slots) {
                String slot = rawSlot.trim();
                if (slot.isEmpty()) continue;
                boolean exists = marRepository
                    .findByMedicationOrderIdAndScheduledDateAndScheduledTimeLabel(mo.getId(), eventDate, slot)
                    .isPresent();
                if (!exists) {
                    MedicationAdministration mar = new MedicationAdministration();
                    mar.setMedicationOrder(mo);
                    mar.setIpAdmission(admission);
                    mar.setIpid(admission.getIpid());
                    mar.setScheduledDate(eventDate);
                    mar.setScheduledTimeLabel(slot);
                    mar.setActionStatus("GIVEN");
                    mar.setPrn(false);
                    mar.setAdministeredAt(eventTime);
                    mar.setAdministeredBy("Staff Nurse");
                    mar.setDoseGiven(mo.getDose());
                    mar.setNotes("Recorded via Model Case Sheet Day " + dayNumber);
                    mar.setCreatedAt(eventTime);
                    marRepository.save(mar);
                }
            }
        }

        // 5. Hospital Procedures / Services (FREE 0.00)
        for (ModelCaseTreatment tr : sheet.getTreatments()) {
            if (!"SERVICE_PROCEDURE".equalsIgnoreCase(tr.getTreatmentType())) continue;
            boolean dueToday = (tr.isDailyRepeat() && dayNumber >= tr.getStartDay()) || tr.getStartDay() == dayNumber;
            if (!dueToday) continue;

            ServiceMaster svc = tr.getServiceId() != null
                ? serviceMasterRepository.findById(tr.getServiceId()).orElse(null)
                : null;
            String svcName = svc != null ? svc.getName() : tr.getServiceNameSnapshot();

            IpServiceOrder srvOrder = new IpServiceOrder();
            srvOrder.setOrderCode(nextCode("SRV-", serviceOrderRepository.findMaxOrderCodeByPrefix("SRV-" + eventDate.format(DATE)), serviceOrderRepository::existsByOrderCode, eventDate));
            srvOrder.setIpAdmission(admission);
            srvOrder.setIpid(admission.getIpid());
            srvOrder.setPmrn(admission.getPmrn());
            srvOrder.setService(svc);
            srvOrder.setServiceCode(svc != null ? svc.getCode() : "PROC");
            srvOrder.setServiceName(svcName);
            srvOrder.setCategoryName(svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Procedures");
            srvOrder.setQuantity(Math.max(1, tr.getQuantity()));
            srvOrder.setEstimatedRate(BigDecimal.ZERO);
            srvOrder.setPriority("ROUTINE");
            srvOrder.setOrderedBy(admission.getDoctor());
            srvOrder.setScheduledAt(eventTime);
            srvOrder.setStatus("COMPLETED");
            srvOrder.setCompletedAt(eventTime);
            srvOrder.setCompletedBy("Staff Nurse");
            srvOrder.setPostToBilling(false);
            srvOrder.setNotes(tr.getInstructions() != null ? tr.getInstructions() : "Case sheet Day " + dayNumber + " treatment");
            srvOrder.setCreatedAt(eventTime);
            IpServiceOrder savedSrv = serviceOrderRepository.save(srvOrder);

            IpCharge charge = buildFreeCharge(admission, svc, svc != null ? svc.getCode() : "PROC", svcName + " (Case Sheet Free)", "Procedures", "WARD_SERVICE", null, eventTime);
            charge.setQuantity(Math.max(1, tr.getQuantity()));
            IpCharge savedCharge = chargeRepository.save(charge);
            savedSrv.setBilledChargeId(savedCharge.getId());
            serviceOrderRepository.save(savedSrv);
        }

        // 6. Day-N Lab & Radiology Investigations (FREE 0.00, Auto-Verified)
        Patient patient = admission.getPatient();
        List<Long> labTestIds = new ArrayList<>();
        Map<Long, LabOrderService.AutoOrderTestOverride> labOverrides = new HashMap<>();
        List<Long> radStudyIds = new ArrayList<>();
        List<ModelCaseInvestigation> bloodRequests = new ArrayList<>();
        for (ModelCaseInvestigation inv : sheet.getInvestigations()) {
            if (inv.getDayNumber() != dayNumber) continue;
            if ("LAB".equalsIgnoreCase(inv.getCategory()) && inv.getLabTestId() != null) {
                labTestIds.add(inv.getLabTestId());
                List<ModelCaseDtos.LabResultParamDto> savedParams = ModelCaseDtos.parseResultValues(inv.getResultValuesJson());
                boolean hasCustomLab = !savedParams.isEmpty()
                    || trimToNull(inv.getDescriptiveFindings()) != null
                    || trimToNull(inv.getDescriptiveImpression()) != null
                    || trimToNull(inv.getCultureOrganism()) != null
                    || trimToNull(inv.getCultureColonyCount()) != null
                    || trimToNull(inv.getPathologistNote()) != null;
                if (hasCustomLab) {
                    List<LabOrderService.AutoParamOverride> paramOverrides = savedParams.stream()
                        .map(p -> new LabOrderService.AutoParamOverride(
                            p.parameterId(),
                            p.parameterName(),
                            p.resultValue(),
                            p.abnormalFlag(),
                            p.remarks()
                        ))
                        .toList();
                    labOverrides.put(
                        inv.getLabTestId(),
                        new LabOrderService.AutoOrderTestOverride(
                            inv.getLabTestId(),
                            paramOverrides,
                            inv.getDescriptiveFindings(),
                            inv.getDescriptiveImpression(),
                            inv.getCultureOrganism(),
                            inv.getCultureColonyCount(),
                            inv.getPathologistNote()
                        )
                    );
                }
            } else if ("RADIOLOGY".equalsIgnoreCase(inv.getCategory()) && inv.getRadiologyStudyId() != null) {
                radStudyIds.add(inv.getRadiologyStudyId());
            } else if ("BLOOD_CENTER".equalsIgnoreCase(inv.getCategory()) && trimToNull(inv.getBloodComponentType()) != null) {
                bloodRequests.add(inv);
            }
        }

        if (!labTestIds.isEmpty()) {
            Long firstChargeId = null;
            for (Long testId : labTestIds.stream().distinct().toList()) {
                ServiceMaster svc = serviceMasterRepository.findByLabTestId(testId).orElse(null);
                IpCharge ch = buildFreeCharge(
                    admission,
                    svc,
                    svc != null ? svc.getCode() : "LAB-" + testId,
                    (svc != null ? svc.getName() : "Lab Investigation") + " (Case Sheet Free)",
                    "Laboratory",
                    "LAB",
                    testId,
                    eventTime
                );
                IpCharge savedCh = chargeRepository.save(ch);
                if (firstChargeId == null) firstChargeId = savedCh.getId();
            }
            labOrderService.createAutoVerifiedFreeOrderWithOverrides(
                "IP",
                patient,
                null,
                admission,
                admission.getDoctor(),
                firstChargeId != null ? "CHG-" + firstChargeId : null,
                "Lab Technician",
                "Consultant Pathologist",
                labTestIds.stream().distinct().toList(),
                labOverrides.isEmpty() ? null : labOverrides,
                eventTime
            );
        }

        if (!radStudyIds.isEmpty()) {
            Long firstRadChargeId = null;
            for (Long studyId : radStudyIds.stream().distinct().toList()) {
                ServiceMaster svc = serviceMasterRepository.findByRadiologyStudyId(studyId).orElse(null);
                IpCharge ch = buildFreeCharge(
                    admission,
                    svc,
                    svc != null ? svc.getCode() : "RAD-" + studyId,
                    (svc != null ? svc.getName() : "Radiology Study") + " (Case Sheet Free)",
                    "Radiology",
                    "RADIOLOGY",
                    null,
                    eventTime
                );
                IpCharge savedCh = chargeRepository.save(ch);
                if (firstRadChargeId == null) firstRadChargeId = savedCh.getId();
            }
            radiologyOrderService.createAutoVerifiedFreeOrder(
                "IP",
                patient,
                null,
                admission,
                admission.getDoctor(),
                firstRadChargeId != null ? "CHG-" + firstRadChargeId : null,
                sheet.getDiagnosisName(),
                "Radiology Technician",
                "Consultant Radiologist",
                "Consultant Radiologist",
                radStudyIds.stream().distinct().toList(),
                eventTime
            );
        }

        if (!bloodRequests.isEmpty() && bloodRequestRepository != null) {
            List<String> commonBloodGroups = List.of("O+", "B+", "A+", "AB+", "O-", "B-");
            String pFullName = (patient.getFirstName() + " " + (patient.getLastName() != null ? patient.getLastName() : "")).trim();
            for (ModelCaseInvestigation bbInv : bloodRequests) {
                String reqCode = nextCode("BBR-", bloodRequestRepository.findMaxCodeByPrefix("BBR-" + eventDate.format(DATE)), bloodRequestRepository::existsByRequestCode, eventDate);
                String bg = trimToNull(bbInv.getBloodGroup());
                String resolvedBg = (bg == null || "AUTO".equalsIgnoreCase(bg))
                    ? commonBloodGroups.get(ThreadLocalRandom.current().nextInt(commonBloodGroups.size()))
                    : bg.toUpperCase(Locale.ROOT);
                int units = bbInv.getBloodUnits() != null && bbInv.getBloodUnits() > 0 ? bbInv.getBloodUnits() : 1;

                BbBloodRequest req = new BbBloodRequest();
                req.setRequestCode(reqCode);
                req.setRequestDateTime(eventTime);
                req.setRequiredDateTime(eventTime);
                req.setPatientScope("IP");
                req.setPatient(patient);
                req.setIpAdmission(admission);
                req.setPmrn(patient.getPmrn());
                req.setOpid(admission.getOpid());
                req.setIpid(admission.getIpid());
                req.setPatientName(pFullName.isEmpty() ? admission.getPmrn() : pFullName);
                req.setAge(patient.getAge());
                req.setGender(patient.getGender());
                req.setWardOrDepartment(admission.getWardName() + " (" + admission.getSpecialization() + ")");
                req.setBedNumber(admission.getBedNumber());
                req.setConsultantDoctor(admission.getDoctor());
                req.setDiagnosis(sheet.getDiagnosisName());
                req.setPatientBloodGroup(resolvedBg);
                req.setComponentRequired(bbInv.getBloodComponentType().trim().toUpperCase(Locale.ROOT));
                req.setUnitsRequested(units);
                req.setUnitsIssued(0);
                req.setPriority(trimToNull(bbInv.getPriority()) != null ? bbInv.getPriority().toUpperCase(Locale.ROOT) : "ROUTINE");
                req.setIndication(trimToNull(bbInv.getClinicalIndication()) != null ? bbInv.getClinicalIndication() : sheet.getDiagnosisName());
                req.setRequestedBy(admission.getDoctor());
                req.setSampleId("SMP-" + reqCode);
                req.setSampleCollectionDate(eventTime);
                req.setSampleReceivedDate(eventTime);
                req.setSampleReceivedBy("Blood Centre Staff");
                req.setSampleType("EDTA");
                req.setLabelVerified(true);
                req.setPatientIdVerified(true);
                req.setSampleCondition("ACCEPTABLE");
                req.setSampleDecision("ACCEPTED");
                req.setStatus("SAMPLE_RECEIVED");
                req.setCreatedAt(eventTime);
                bloodRequestRepository.save(req);
            }
        }

        admission.setLastCaseDayApplied(dayNumber);
        admissionRepository.save(admission);
    }

    @Transactional
    public synchronized void syncElapsedDays(IpAdmission admission, LocalDateTime asOf) {
        requireSystemAdmission(admission);
        if (admission.getModelCaseSheetId() == null || admission.getAdmitDateTime() == null) return;
        int planned = admission.getPlannedStayDays() != null ? admission.getPlannedStayDays() : 1;
        long elapsedDays = Math.max(1L, ChronoUnit.DAYS.between(admission.getAdmitDateTime().toLocalDate(), asOf.toLocalDate()) + 1L);
        int targetDay = (int) Math.min(planned, elapsedDays);
        int startDay = (admission.getLastCaseDayApplied() != null ? admission.getLastCaseDayApplied() : 0) + 1;
        for (int d = startDay; d <= targetDay; d++) {
            recordHospitalDayProgress(admission, d);
        }
    }

    @Transactional
    public synchronized void finalizeDischargeFromCaseSheet(IpAdmission admission) {
        requireSystemAdmission(admission);
        if (admission.getModelCaseSheetId() == null) return;

        int planned = admission.getPlannedStayDays() != null ? admission.getPlannedStayDays() : 1;
        int startDay = (admission.getLastCaseDayApplied() != null ? admission.getLastCaseDayApplied() : 0) + 1;
        for (int d = startDay; d <= planned; d++) {
            recordHospitalDayProgress(admission, d);
        }

        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(admission.getModelCaseSheetId()).orElse(null);
        if (sheet == null) return;

        // Close active med orders & diet orders
        for (MedicationOrder mo : medicationOrderRepository.search(admission.getIpid(), null, "ACTIVE")) {
            mo.setStatus("COMPLETED");
            medicationOrderRepository.save(mo);
        }
        for (IpDietOrder d : dietRepository.findByIpAdmissionIdAndStatusIgnoreCase(admission.getId(), "ACTIVE")) {
            d.setStatus("STOPPED");
            d.setEndDateTime(LocalDateTime.now());
            dietRepository.save(d);
        }
        for (NursingCarePlan ncp : carePlanRepository.search(admission.getIpid(), null, "ACTIVE")) {
            ncp.setStatus("ACHIEVED");
            carePlanRepository.save(ncp);
        }

        LocalDateTime now = LocalDateTime.now();
        IpDischargeSummary summary = dischargeSummaryRepository.findByIpidWithAdmission(admission.getIpid())
            .orElseGet(() -> {
                IpDischargeSummary ds = new IpDischargeSummary();
                ds.setSummaryCode(nextCode("DS-", dischargeSummaryRepository.findMaxSummaryCodeByPrefix("DS-" + now.toLocalDate().format(DATE)), dischargeSummaryRepository::existsBySummaryCode, now.toLocalDate()));
                ds.setIpAdmission(admission);
                ds.setIpid(admission.getIpid());
                ds.setPmrn(admission.getPmrn());
                return ds;
            });

        summary.setAdmissionDiagnosis(sheet.getDiagnosisName());
        summary.setFinalDiagnosis(
            trimToNull(sheet.getFinalDiagnosis()) != null ? sheet.getFinalDiagnosis() : sheet.getDiagnosisName()
        );
        summary.setHospitalCourse(
            trimToNull(sheet.getHospitalCourseTemplate()) != null
                ? sheet.getHospitalCourseTemplate()
                : "Patient admitted with " + sheet.getDiagnosisName() + ", treated conservatively as per department protocol over " + planned + " days, responded well, and discharged in stable condition."
        );
        summary.setProceduresPerformed(sheet.getProceduresPerformedSummary());
        summary.setConditionOnDischarge(trimToNull(sheet.getConditionOnDischarge()) != null ? sheet.getConditionOnDischarge() : "IMPROVED");
        summary.setDischargeType("NORMAL");
        summary.setDischargeMedications(sheet.getDischargeMedicationsText());
        summary.setDietAndActivityAdvice(
            trimToNull(sheet.getDietAndActivityAdvice()) != null
                ? sheet.getDietAndActivityAdvice()
                : "Continue balanced diet and adequate hydration."
        );
        int followUpDays = sheet.getFollowUpDays() != null ? sheet.getFollowUpDays() : 7;
        summary.setFollowUpDate(now.toLocalDate().plusDays(followUpDays));
        summary.setFollowUpInstructions(
            trimToNull(sheet.getFollowUpInstructions()) != null
                ? sheet.getFollowUpInstructions()
                : "Review in " + admission.getSpecialization() + " OPD after " + followUpDays + " days."
        );
        summary.setNursingCleared(true);
        summary.setNursingClearedBy("Staff Nurse");
        summary.setNursingClearedAt(now);
        summary.setBillingCleared(true);
        summary.setBillingClearedBy("SYSTEM");
        summary.setBillingClearedAt(now);
        summary.setPharmacyCleared(true);
        summary.setStatus("FINALIZED");
        summary.setFinalizedAt(now);
        summary.setFinalizedBy(admission.getDoctor());
        dischargeSummaryRepository.save(summary);
    }

    private void requireSystemAdmission(IpAdmission admission) {
        if (admission == null || !"SYSTEM".equalsIgnoreCase(admission.getDataSource())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Model Case Sheets apply strictly to SYSTEM-generated IP admissions"
            );
        }
    }

    private NursingVitalsRecord buildVitalsRecord(
        IpAdmission admission,
        ClinicalModelCaseSheet sheet,
        ModelCaseDayNote dayTemplate,
        String resolvedShift,
        int dayNumber,
        LocalDateTime eventTime
    ) {
        Random rng = ThreadLocalRandom.current();
        NursingVitalsRecord rec = new NursingVitalsRecord();
        rec.setIpAdmission(admission);
        rec.setIpid(admission.getIpid());
        rec.setRecordedAt(eventTime);
        rec.setShift(resolvedShift);

        double tMin = sheet.getTempMinF() != null ? sheet.getTempMinF().doubleValue() : 97.6;
        double tMax = sheet.getTempMaxF() != null ? Math.max(tMin, sheet.getTempMaxF().doubleValue()) : 99.4;
        double temp = tMin == tMax ? tMin : tMin + rng.nextDouble() * (tMax - tMin);
        rec.setTempF(BigDecimal.valueOf(temp).setScale(1, RoundingMode.HALF_UP));

        rec.setPulseBpm(randomInt(rng, sheet.getPulseMin(), sheet.getPulseMax(), 72, 92));
        rec.setBpSystolic(randomInt(rng, sheet.getBpSysMin(), sheet.getBpSysMax(), 110, 130));
        rec.setBpDiastolic(randomInt(rng, sheet.getBpDiaMin(), sheet.getBpDiaMax(), 70, 84));
        rec.setRespRate(randomInt(rng, sheet.getRespRateMin(), sheet.getRespRateMax(), 16, 20));
        rec.setSpo2Pct(randomInt(rng, sheet.getSpo2Min(), sheet.getSpo2Max(), 96, 99));
        rec.setAlertFlag("NORMAL");
        rec.setRecordedByNurse("Staff Nurse");
        rec.setNotes(
            dayTemplate != null && trimToNull(dayTemplate.getNursingShiftNote()) != null
                ? dayTemplate.getNursingShiftNote()
                : "Day " + dayNumber + " vitals recorded; patient stable."
        );
        rec.setCreatedAt(eventTime);
        return rec;
    }

    private int randomInt(Random rng, Integer minVal, Integer maxVal, int defMin, int defMax) {
        int lo = minVal != null ? minVal : defMin;
        int hi = maxVal != null ? Math.max(lo, maxVal) : Math.max(lo, defMax);
        return lo == hi ? lo : rng.nextInt(lo, hi + 1);
    }

    private IpCharge buildFreeCharge(
        IpAdmission adm,
        ServiceMaster svc,
        String itemCode,
        String description,
        String categoryName,
        String sourceType,
        Long labTestId,
        LocalDateTime eventTime
    ) {
        IpCharge ch = new IpCharge();
        ch.setIpAdmission(adm);
        ch.setIpid(adm.getIpid());
        ch.setPatient(adm.getPatient());
        ch.setChargeDate(eventTime);
        ch.setCreatedAt(eventTime);
        ch.setService(svc);
        ch.setItemCode(itemCode);
        ch.setDescription(description);
        ch.setCategoryName(categoryName);
        ch.setWardName(adm.getWardName());
        ch.setBedNumber(adm.getBedNumber());
        ch.setQuantity(1);
        ch.setUnitPrice(BigDecimal.ZERO);
        ch.setDiscountAmount(BigDecimal.ZERO);
        ch.setNetAmount(BigDecimal.ZERO);
        ch.setSourceType(sourceType);
        ch.setLabTestId(labTestId);
        return ch;
    }

    private String defaultScheduleTimes(String freq) {
        return switch (freq) {
            case "OD" -> "08:00";
            case "TDS" -> "08:00,14:00,20:00";
            case "QID" -> "06:00,12:00,18:00,22:00";
            case "STAT" -> "STAT";
            default -> "08:00,20:00";
        };
    }

    private String nextCode(String basePrefix, Optional<String> maxCode, Predicate<String> existsCheck, LocalDate date) {
        String fullPrefix = basePrefix + date.format(DATE);
        long serial = 1L;
        if (maxCode.isPresent() && maxCode.get().startsWith(fullPrefix)) {
            try {
                serial = Long.parseLong(maxCode.get().substring(fullPrefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                serial = 1L;
            }
        }
        String candidate = fullPrefix + String.format("%04d", serial);
        while (existsCheck.test(candidate)) {
            serial++;
            candidate = fullPrefix + String.format("%04d", serial);
        }
        return candidate;
    }

    private String normalizeRoundType(String rawRoundType) {
        String rt = trimToNull(rawRoundType);
        if (rt == null) return "MORNING";
        String up = rt.toUpperCase(Locale.ROOT);
        return "AFTERNOON".equals(up) ? "EVENING" : up;
    }

    private String normalizeShift(String rawShift, String fallbackRoundType) {
        String s = trimToNull(rawShift);
        if (s != null) {
            String up = s.toUpperCase(Locale.ROOT);
            if ("AFTERNOON".equals(up)) return "EVENING";
            if ("MORNING".equals(up) || "EVENING".equals(up) || "NIGHT".equals(up)) return up;
        }
        return switch (fallbackRoundType) {
            case "EVENING", "NIGHT" -> fallbackRoundType;
            default -> "MORNING";
        };
    }

    private LocalDateTime resolveShiftTime(
        LocalDate eventDate,
        String rawRoundType,
        LocalDateTime admitDt,
        LocalDateTime fallbackEventTime,
        LocalDateTime now
    ) {
        String up = rawRoundType != null ? rawRoundType.trim().toUpperCase(Locale.ROOT) : "MORNING";
        LocalTime slotTime = switch (up) {
            case "AFTERNOON", "EVENING" -> LocalTime.of(14, 30);
            case "NIGHT" -> LocalTime.of(21, 30);
            case "SPECIALIST" -> LocalTime.of(11, 30);
            case "EMERGENCY" -> fallbackEventTime != null ? fallbackEventTime.toLocalTime() : LocalTime.of(10, 0);
            default -> LocalTime.of(9, 0);
        };
        LocalDateTime candidate = LocalDateTime.of(eventDate, slotTime);
        if (admitDt != null && eventDate.equals(admitDt.toLocalDate()) && candidate.isBefore(admitDt)) {
            candidate = admitDt;
        }
        if (now != null && candidate.isAfter(now)) {
            candidate = now;
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
