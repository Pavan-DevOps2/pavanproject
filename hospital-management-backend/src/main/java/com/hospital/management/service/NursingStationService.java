package com.hospital.management.service;

import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpPatientSnapshotResponse;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanRequest;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingDashboardResponse;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.Phase4Dtos.*;
import com.hospital.management.dto.RoundAcknowledgeRequest;
import com.hospital.management.dto.RoundAcknowledgeResponse;
import com.hospital.management.dto.ShiftHandoverResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.NursingCarePlan;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingHandoverItem;
import com.hospital.management.entity.NursingLineTracker;
import com.hospital.management.entity.NursingProgressNote;
import com.hospital.management.entity.NursingShiftHandover;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingLineTrackerRepository;
import com.hospital.management.repository.NursingProgressNoteRepository;
import com.hospital.management.repository.NursingShiftHandoverRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class NursingStationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> TASK_STATUSES = Set.of("PENDING", "IN_PROGRESS", "COMPLETED", "MISSED", "CANCELLED");
    private static final Set<String> MAR_ACTIONS = Set.of("GIVEN", "HELD", "REFUSED", "MISSED");
    private static final Set<String> SHIFTS = Set.of("MORNING", "EVENING", "NIGHT");
    private static final Pattern DURATION_PATTERN = Pattern.compile("(?i)(?:[x×]|for)\\s*(\\d+)\\s*(?:d|day|days)\\b|\\((\\d+)\\s*(?:d|day|days)\\)");
    private static final Pattern FREQ_PATTERN = Pattern.compile("(?i)\\b(SOS|PRN|QID|TID|TDS|BD|OD|HS|STAT|Q4H|Q6H|Q8H|Q12H)\\b");
    private static final Pattern FREQ_PHRASE_PATTERN = Pattern.compile("(?i)\\b(once\\s+daily|twice\\s+daily|thrice\\s+daily|when\\s+required|if\\s+needed|at\\s+bedtime)\\b");
    private static final Pattern ROUTE_PATTERN = Pattern.compile("(?i)\\b(SUBCUTANEOUS|INHALATION|NEBULIZATION|TRANSDERMAL|INTRADERMAL|OPHTHALMIC|TOPICAL|ORAL|NASAL|OTIC|NEB|IV|IM|SC|SL|PR|PO|EYE|EAR)\\b");
    private static final Pattern DOSE_PATTERN = Pattern.compile("(?i)\\b(\\d+(?:\\.\\d+)?\\s*(?:mg|gm|mcg|ug|ml|iu|units?|tablets?|tabs?|capsules?|caps?|drops?|puffs?|tsp|amp|vial|sachet|g|l)s?)\\b");
    private static final Pattern FORM_PREFIX_PATTERN = Pattern.compile("(?i)^(?:tab|cap|inj|syp|syrup|susp|suspension|drop|drops|oint|ointment|cream|gel|neb|nebulization|inhaler|spray|iv|sol|solution)\\.?\\b");

    private final IpAdmissionRepository admissionRepository;
    private final IpDietOrderRepository dietOrderRepository;
    private final NursingCarePlanRepository carePlanRepository;
    private final NursingCareTaskRepository careTaskRepository;
    private final MedicationOrderRepository medicationOrderRepository;
    private final MedicationAdministrationRepository marRepository;
    private final NursingVitalsRecordRepository vitalsRepository;
    private final NursingShiftHandoverRepository handoverRepository;
    private IpDailyRoundNoteRepository roundRepository;
    private IpServiceOrderRepository serviceOrderRepository;
    private NursingProgressNoteRepository progressNoteRepository;

    @Autowired(required = false)
    private IdSequenceService sequenceService;
    private NursingLineTrackerRepository lineTrackerRepository;
    private IpDischargeSummaryRepository dischargeSummaryRepository;
    private IpDischargeSummaryService dischargeSummaryService;

    public NursingStationService(
        IpAdmissionRepository admissionRepository,
        IpDietOrderRepository dietOrderRepository,
        NursingCarePlanRepository carePlanRepository,
        NursingCareTaskRepository careTaskRepository,
        MedicationOrderRepository medicationOrderRepository,
        MedicationAdministrationRepository marRepository,
        NursingVitalsRecordRepository vitalsRepository,
        NursingShiftHandoverRepository handoverRepository
    ) {
        this.admissionRepository = admissionRepository;
        this.dietOrderRepository = dietOrderRepository;
        this.carePlanRepository = carePlanRepository;
        this.careTaskRepository = careTaskRepository;
        this.medicationOrderRepository = medicationOrderRepository;
        this.marRepository = marRepository;
        this.vitalsRepository = vitalsRepository;
        this.handoverRepository = handoverRepository;
    }

    @Autowired(required = false)
    public void setRoundRepository(IpDailyRoundNoteRepository roundRepository) {
        this.roundRepository = roundRepository;
    }

    @Autowired(required = false)
    public void setServiceOrderRepository(IpServiceOrderRepository serviceOrderRepository) {
        this.serviceOrderRepository = serviceOrderRepository;
    }

    @Autowired(required = false)
    public void setProgressNoteRepository(NursingProgressNoteRepository progressNoteRepository) {
        this.progressNoteRepository = progressNoteRepository;
    }

    @Autowired(required = false)
    public void setLineTrackerRepository(NursingLineTrackerRepository lineTrackerRepository) {
        this.lineTrackerRepository = lineTrackerRepository;
    }

    @Autowired(required = false)
    public void setDischargeSummaryRepository(IpDischargeSummaryRepository dischargeSummaryRepository) {
        this.dischargeSummaryRepository = dischargeSummaryRepository;
    }

    @Autowired(required = false)
    public void setDischargeSummaryService(IpDischargeSummaryService dischargeSummaryService) {
        this.dischargeSummaryService = dischargeSummaryService;
    }

    // ---- 1. Nurse Dashboard ----

    @Transactional
    public NursingDashboardResponse getDashboard(String wardName) {
        String wf = trimToNull(wardName);
        List<IpAdmission> admitted = admissionRepository.search("", "ADMITTED").stream()
            .filter(a -> wf == null || wf.equalsIgnoreCase(a.getWardName()))
            .sorted(Comparator.comparing(IpAdmission::getWardName).thenComparing(IpAdmission::getBedNumber))
            .toList();

        ensureMarSlotsForDate(LocalDate.now(), null, wf);

        List<NursingCareTask> openTasks = careTaskRepository.search(null, wf, "ALL").stream()
            .filter(t -> "PENDING".equalsIgnoreCase(t.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(t.getStatus()))
            .toList();

        List<MedicationAdministration> todayMeds = marRepository.findScheduleForDate(LocalDate.now(), null, wf).stream()
            .filter(m -> "DUE".equalsIgnoreCase(m.getActionStatus()))
            .toList();

        List<IpDietOrder> activeDiets = dietOrderRepository.search(null, wf, "ACTIVE");
        Map<String, IpDietOrder> dietByIpid = new HashMap<>();
        for (IpDietOrder d : activeDiets) {
            dietByIpid.putIfAbsent(d.getIpid(), d);
        }

        List<NursingVitalsRecord> allVitals = vitalsRepository.search(null, wf, "ALL");
        Map<String, NursingVitalsRecord> latestVitalsByIpid = new HashMap<>();
        for (NursingVitalsRecord v : allVitals) {
            latestVitalsByIpid.putIfAbsent(v.getIpid(), v);
        }

        Set<String> admittedIpids = admitted.stream()
            .map(a -> a.getIpid().toUpperCase())
            .collect(Collectors.toSet());

        Map<String, IpDailyRoundNote> latestRoundByIpid = new HashMap<>();
        long unacknowledgedRoundsCount = 0;
        if (roundRepository != null) {
            List<IpDailyRoundNote> allRounds = roundRepository.search(null, wf);
            for (IpDailyRoundNote r : allRounds) {
                latestRoundByIpid.putIfAbsent(r.getIpid(), r);
                if (admittedIpids.contains(r.getIpid().toUpperCase()) && !r.isNurseAcknowledged()) {
                    unacknowledgedRoundsCount++;
                }
            }
        }

        long unacknowledgedDietsCount = activeDiets.stream()
            .filter(d -> admittedIpids.contains(d.getIpid().toUpperCase()) && !d.isNurseAcknowledged())
            .count();

        Map<String, Long> pendingServicesByIpid = new HashMap<>();
        long pendingWardServicesCount = 0;
        if (serviceOrderRepository != null) {
            for (IpServiceOrder s : serviceOrderRepository.search(null, wf, "ALL")) {
                if (admittedIpids.contains(s.getIpid().toUpperCase())
                    && ("ORDERED".equalsIgnoreCase(s.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(s.getStatus()))) {
                    pendingWardServicesCount++;
                    pendingServicesByIpid.merge(s.getIpid().toUpperCase(), 1L, Long::sum);
                }
            }
        }

        LocalDateTime now = LocalDateTime.now();
        long overdueTasks = openTasks.stream().filter(t -> t.getDueAt() != null && t.getDueAt().isBefore(now)).count();

        List<NursingDashboardResponse.WardPatientBoardItem> board = new ArrayList<>();
        long criticalCount = 0;
        long npoCount = 0;

        for (IpAdmission a : admitted) {
            IpDietOrder diet = dietByIpid.get(a.getIpid());
            boolean isNpo = diet != null && diet.isNpo();
            if (isNpo) npoCount++;

            long patientOpenTasks = openTasks.stream().filter(t -> t.getIpid().equalsIgnoreCase(a.getIpid())).count();
            long patientDueMeds = todayMeds.stream().filter(m -> m.getIpid().equalsIgnoreCase(a.getIpid())).count();

            NursingVitalsRecord lv = latestVitalsByIpid.get(a.getIpid());
            String vitalsSummary = formatVitalsSummary(lv);
            String alertFlag = lv != null ? lv.getAlertFlag() : "NONE";
            if ("CRITICAL".equalsIgnoreCase(alertFlag)) criticalCount++;

            IpDailyRoundNote lr = latestRoundByIpid.get(a.getIpid());
            long patientPendingServices = pendingServicesByIpid.getOrDefault(a.getIpid().toUpperCase(), 0L);

            String pName = a.getPatient() != null
                ? (a.getPatient().getFirstName() + " " + (a.getPatient().getLastName() != null ? a.getPatient().getLastName() : "")).trim()
                : "";

            board.add(new NursingDashboardResponse.WardPatientBoardItem(
                a.getId(),
                a.getIpid(),
                a.getPmrn(),
                pName,
                a.getPatient() != null ? a.getPatient().getAge() : null,
                a.getPatient() != null ? a.getPatient().getGender() : null,
                a.getWardName(),
                a.getBedNumber(),
                a.getBedType(),
                a.getDoctor(),
                a.getSpecialization(),
                a.getAdmitDateTime(),
                diet != null ? diet.getDietType() : null,
                isNpo,
                patientOpenTasks,
                patientDueMeds,
                vitalsSummary,
                alertFlag,
                lr != null ? lr.getRoundCode() : null,
                lr != null ? lr.getRoundDateTime() : null,
                lr != null ? lr.getDoctorName() : null,
                lr != null ? lr.getSeverityFlag() : null,
                lr != null ? lr.getPlanAndAdvice() : null,
                lr == null || lr.isNurseAcknowledged(),
                diet != null ? diet.getInstructions() : null,
                diet != null ? diet.getAllergiesAndRestrictions() : null,
                diet != null ? diet.getCaloriesTarget() : null,
                diet == null || diet.isNurseAcknowledged(),
                patientPendingServices
            ));
        }

        long overdueLinesCount = 0;
        if (lineTrackerRepository != null) {
            LocalDateTime nowCheck = LocalDateTime.now();
            overdueLinesCount = lineTrackerRepository.search(null, wf, "ACTIVE").stream()
                .filter(l -> admittedIpids.contains(l.getIpid().toUpperCase())
                    && l.getDueReplacementAt() != null
                    && l.getDueReplacementAt().isBefore(nowCheck))
                .count();
        }

        LocalDate today = LocalDate.now();
        long todayDischargedCount = admissionRepository.countDischargedInRange(
            today.atStartOfDay(),
            today.plusDays(1).atStartOfDay(),
            wf
        );

        return new NursingDashboardResponse(
            admitted.size(),
            todayDischargedCount,
            openTasks.size(),
            overdueTasks,
            todayMeds.size(),
            criticalCount,
            npoCount,
            unacknowledgedRoundsCount,
            unacknowledgedDietsCount,
            pendingWardServicesCount,
            overdueLinesCount,
            board
        );
    }

    // ---- 2. Nursing Care Plans & Tasks ----

    @Transactional(readOnly = true)
    public List<NursingCarePlanResponse> listCarePlans(String ipid, String wardName, String status) {
        return carePlanRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(NursingCarePlanResponse::from)
            .toList();
    }

    @Transactional
    public NursingCarePlanResponse createCarePlan(NursingCarePlanRequest r) {
        IpAdmission adm = requireAdmittedPatient(r.ipid());
        NursingCarePlan plan = new NursingCarePlan();
        plan.setPlanCode(nextCode("NCP-", carePlanRepository.findMaxPlanCodeByPrefix("NCP-" + LocalDate.now().format(DATE)), carePlanRepository::existsByPlanCode));
        plan.setIpAdmission(adm);
        plan.setIpid(adm.getIpid());
        plan.setPmrn(adm.getPmrn());
        plan.setNursingDiagnosis(r.nursingDiagnosis().trim());
        plan.setExpectedGoal(trimToNull(r.expectedGoal()));
        plan.setInterventions(trimToNull(r.interventions()));
        plan.setPriority(trimOrDefault(r.priority(), "ROUTINE").toUpperCase());
        plan.setTargetDate(r.targetDate());
        plan.setStatus("ACTIVE");
        plan.setCreatedByNurse(SecurityUtils.currentUsernameOrSystem());
        return NursingCarePlanResponse.from(carePlanRepository.save(plan));
    }

    @Transactional
    public NursingCarePlanResponse updateCarePlanStatus(Long id, String nextStatus) {
        NursingCarePlan plan = carePlanRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Care plan not found"));
        String st = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!Set.of("ACTIVE", "ACHIEVED", "DISCONTINUED").contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported care plan status: " + nextStatus);
        }
        plan.setStatus(st);
        return NursingCarePlanResponse.from(carePlanRepository.save(plan));
    }

    @Transactional(readOnly = true)
    public List<NursingTaskResponse> listTasks(String ipid, String wardName, String status) {
        return careTaskRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(NursingTaskResponse::from)
            .toList();
    }

    @Transactional
    public NursingTaskResponse createTask(NursingTaskRequest r) {
        IpAdmission adm = requireAdmittedPatient(r.ipid());
        NursingCarePlan plan = null;
        if (r.carePlanId() != null) {
            plan = carePlanRepository.findById(r.carePlanId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Care plan not found"));
        }

        NursingCareTask task = new NursingCareTask();
        task.setCarePlan(plan);
        task.setIpAdmission(adm);
        task.setIpid(adm.getIpid());
        task.setTaskCategory(trimOrDefault(r.taskCategory(), "GENERAL").toUpperCase());
        task.setTitle(r.title().trim());
        task.setInstructions(trimToNull(r.instructions()));
        task.setPriority(trimOrDefault(r.priority(), "ROUTINE").toUpperCase());
        task.setFrequency(trimOrDefault(r.frequency(), "ONCE").toUpperCase());
        task.setDueAt(r.dueAt() != null ? r.dueAt() : LocalDateTime.now().plusHours(1));
        task.setStatus("PENDING");
        task.setAssignedNurse(trimToNull(r.assignedNurse()));
        task.setSourceRoundId(r.sourceRoundId());
        task.setOrderedByDoctor(trimToNull(r.orderedByDoctor()));
        return NursingTaskResponse.from(careTaskRepository.save(task));
    }

    @Transactional
    public NursingTaskResponse updateTaskStatus(Long id, String nextStatus, String completionNotes) {
        NursingCareTask task = careTaskRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nursing task not found"));
        String st = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!TASK_STATUSES.contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported task status: " + nextStatus);
        }
        task.setStatus(st);
        if ("COMPLETED".equals(st)) {
            task.setCompletedAt(LocalDateTime.now());
            task.setCompletedBy(SecurityUtils.currentUsernameOrSystem());
        }
        if (completionNotes != null) {
            task.setCompletionNotes(trimToNull(completionNotes));
        }
        return NursingTaskResponse.from(careTaskRepository.save(task));
    }

    // ---- 3. Medication Administration (MAR) ----

    @Transactional(readOnly = true)
    public List<MedicationOrderResponse> listMedicationOrders(String ipid, String wardName, String status) {
        return medicationOrderRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(MedicationOrderResponse::from)
            .toList();
    }

    @Transactional
    public MedicationOrderResponse createMedicationOrder(MedicationOrderRequest r) {
        IpAdmission adm = requireAdmittedPatient(r.ipid());
        String freq = trimOrDefault(r.frequency(), "BD").toUpperCase();
        String times = trimToNull(r.scheduleTimes());
        if (times == null) {
            times = defaultScheduleTimes(freq);
        }

        MedicationOrder mo = new MedicationOrder();
        mo.setOrderCode(nextCode("MED-", medicationOrderRepository.findMaxOrderCodeByPrefix("MED-" + LocalDate.now().format(DATE)), medicationOrderRepository::existsByOrderCode));
        mo.setIpAdmission(adm);
        mo.setIpid(adm.getIpid());
        mo.setPmrn(adm.getPmrn());
        mo.setDrugName(r.drugName().trim());
        mo.setDose(r.dose().trim());
        mo.setRoute(trimOrDefault(r.route(), "ORAL").toUpperCase());
        mo.setFrequency(freq);
        mo.setScheduleTimes(times);
        mo.setOrderedByDoctor(trimOrDefault(r.orderedByDoctor(), adm.getDoctor()));
        mo.setStartDate(r.startDate() != null ? r.startDate() : LocalDate.now());
        mo.setEndDate(r.endDate());
        mo.setInstructions(trimToNull(r.instructions()));
        mo.setStatus("ACTIVE");

        MedicationOrder saved = medicationOrderRepository.save(mo);
        ensureMarSlotsForOrder(saved, LocalDate.now());
        return MedicationOrderResponse.from(saved);
    }

    @Transactional
    public MedicationOrderResponse updateMedicationOrderStatus(Long orderId, String nextStatus) {
        MedicationOrder mo = medicationOrderRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication order not found"));
        String st = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!Set.of("ACTIVE", "HOLD", "COMPLETED", "DISCONTINUED").contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported medication order status: " + nextStatus);
        }
        mo.setStatus(st);
        return MedicationOrderResponse.from(medicationOrderRepository.save(mo));
    }

    @Transactional
    public List<MedicationOrderResponse.MarLogItem> getOrGenerateMarSchedule(LocalDate date, String ipid, String wardName) {
        LocalDate target = date != null ? date : LocalDate.now();
        String ipidFilter = trimToNull(ipid);
        String wardFilter = trimToNull(wardName);
        ensureMarSlotsForDate(target, ipidFilter, wardFilter);
        return marRepository.findScheduleForDate(target, ipidFilter, wardFilter).stream()
            .map(MedicationOrderResponse.MarLogItem::from)
            .toList();
    }

    @Transactional
    public MedicationOrderResponse.MarLogItem recordMarAction(Long slotId, String actionStatus, String doseGiven, String notes) {
        MedicationAdministration log = marRepository.findById(slotId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MAR entry not found"));
        String st = actionStatus == null ? "" : actionStatus.trim().toUpperCase();
        if (!MAR_ACTIONS.contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported MAR action: " + actionStatus);
        }
        log.setActionStatus(st);
        log.setAdministeredAt(LocalDateTime.now());
        log.setAdministeredBy(SecurityUtils.currentUsernameOrSystem());
        log.setDoseGiven(trimOrDefault(doseGiven, log.getMedicationOrder().getDose()));
        if (notes != null) {
            log.setNotes(trimToNull(notes));
        }
        return MedicationOrderResponse.MarLogItem.from(marRepository.save(log));
    }

    @Transactional
    public MedicationOrderResponse.MarLogItem recordPrnDose(Long orderId, String doseGiven, String notes) {
        MedicationOrder mo = medicationOrderRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication order not found"));
        if (!"ACTIVE".equalsIgnoreCase(mo.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medication order is not ACTIVE");
        }
        MedicationAdministration log = new MedicationAdministration();
        log.setMedicationOrder(mo);
        log.setIpAdmission(mo.getIpAdmission());
        log.setIpid(mo.getIpid());
        log.setScheduledDate(LocalDate.now());
        log.setScheduledTimeLabel("SOS-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        log.setActionStatus("GIVEN");
        log.setPrn(true);
        log.setAdministeredAt(LocalDateTime.now());
        log.setAdministeredBy(SecurityUtils.currentUsernameOrSystem());
        log.setDoseGiven(trimOrDefault(doseGiven, mo.getDose()));
        log.setNotes(trimToNull(notes));
        return MedicationOrderResponse.MarLogItem.from(marRepository.save(log));
    }

    // ---- 4. Vitals Monitoring ----

    @Transactional(readOnly = true)
    public List<NursingVitalsResponse> listVitals(String ipid, String wardName, String alertFlag) {
        return vitalsRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(alertFlag, "ALL")).stream()
            .map(NursingVitalsResponse::from)
            .toList();
    }

    @Transactional
    public NursingVitalsResponse recordVitals(NursingVitalsRequest r) {
        IpAdmission adm = requireAdmittedPatient(r.ipid());
        String shift = trimOrDefault(r.shift(), detectCurrentShift()).toUpperCase();
        if (!SHIFTS.contains(shift)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid shift: " + r.shift());
        }

        NursingVitalsRecord rec = new NursingVitalsRecord();
        rec.setIpAdmission(adm);
        rec.setIpid(adm.getIpid());
        rec.setRecordedAt(r.recordedAt() != null ? r.recordedAt() : LocalDateTime.now());
        rec.setShift(shift);
        rec.setTempF(r.tempF());
        rec.setPulseBpm(r.pulseBpm());
        rec.setBpSystolic(r.bpSystolic());
        rec.setBpDiastolic(r.bpDiastolic());
        rec.setRespRate(r.respRate());
        rec.setSpo2Pct(r.spo2Pct());
        rec.setBloodSugarMgDl(r.bloodSugarMgDl());
        rec.setPainScore(r.painScore());
        rec.setGcsScore(r.gcsScore());
        rec.setIntakeMl(r.intakeMl());
        rec.setOutputMl(r.outputMl());
        rec.setAlertFlag(evaluateAlertFlag(r));
        rec.setMewsScore(computeMewsScore(r));
        rec.setRecordedByNurse(SecurityUtils.currentUsernameOrSystem());
        rec.setNotes(trimToNull(r.notes()));

        return NursingVitalsResponse.from(vitalsRepository.save(rec));
    }

    @Transactional(readOnly = true)
    public IpPatientSnapshotResponse.FluidBalanceSummary getFluidBalance24h(String ipid) {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        int totalIntake = 0;
        int totalOutput = 0;
        int count = 0;
        for (NursingVitalsRecord v : vitalsRepository.search(trimToNull(ipid), null, "ALL")) {
            if (v.getRecordedAt() != null && !v.getRecordedAt().isBefore(cutoff)) {
                if (v.getIntakeMl() != null || v.getOutputMl() != null) {
                    count++;
                    totalIntake += v.getIntakeMl() != null ? v.getIntakeMl() : 0;
                    totalOutput += v.getOutputMl() != null ? v.getOutputMl() : 0;
                }
            }
        }
        return new IpPatientSnapshotResponse.FluidBalanceSummary(totalIntake, totalOutput, totalIntake - totalOutput, count);
    }

    // ---- 5. Handover & Shift Reports ----

    @Transactional(readOnly = true)
    public List<ShiftHandoverResponse> listHandovers(String wardName, String status) {
        return handoverRepository.search(trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(ShiftHandoverResponse::from)
            .toList();
    }

    @Transactional
    public ShiftHandoverResponse generateOrGetHandover(LocalDate shiftDate, String shiftType, String wardName) {
        String ward = trimToNull(wardName);
        if (ward == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ward name is required for shift handover");
        }
        LocalDate date = shiftDate != null ? shiftDate : LocalDate.now();
        String shift = trimOrDefault(shiftType, detectCurrentShift()).toUpperCase();
        if (!SHIFTS.contains(shift)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid shiftType: " + shiftType);
        }

        Optional<NursingShiftHandover> existing = handoverRepository
            .findByShiftDateAndShiftTypeIgnoreCaseAndWardNameIgnoreCase(date, shift, ward);
        if (existing.isPresent()) {
            return ShiftHandoverResponse.from(handoverRepository.findDetailedById(existing.get().getId()).orElse(existing.get()));
        }

        List<IpAdmission> wardPatients = admissionRepository.search("", "ADMITTED").stream()
            .filter(a -> ward.equalsIgnoreCase(a.getWardName()))
            .sorted(Comparator.comparing(IpAdmission::getBedNumber))
            .toList();

        NursingShiftHandover handover = new NursingShiftHandover();
        handover.setHandoverCode(nextCode("HND-", handoverRepository.findMaxHandoverCodeByPrefix("HND-" + date.format(DATE)), handoverRepository::existsByHandoverCode));
        handover.setShiftDate(date);
        handover.setShiftType(shift);
        handover.setWardName(ward);
        handover.setOutgoingNurse(SecurityUtils.currentUsernameOrSystem());
        handover.setAdmittedCount(wardPatients.size());
        handover.setStatus("DRAFT");

        int criticalCount = 0;
        for (IpAdmission adm : wardPatients) {
            List<NursingVitalsRecord> recentVitals = vitalsRepository.findTop5ByIpidOrderByRecordedAtDescIdDesc(adm.getIpid());
            NursingVitalsRecord lv = recentVitals.isEmpty() ? null : recentVitals.get(0);
            if (lv != null && "CRITICAL".equalsIgnoreCase(lv.getAlertFlag())) {
                criticalCount++;
            }

            List<IpDietOrder> diets = dietOrderRepository.findByIpAdmissionIdAndStatusIgnoreCase(adm.getId(), "ACTIVE");
            IpDietOrder activeDiet = diets.isEmpty() ? null : diets.get(0);
            String dietSummary = activeDiet != null
                ? (activeDiet.isNpo() ? "NPO (Nil By Mouth)" : activeDiet.getDietType())
                : "Not ordered";

            int pendingTasks = careTaskRepository.findByIpAdmissionIdAndStatusIn(adm.getId(), List.of("PENDING", "IN_PROGRESS")).size();
            long dueMeds = marRepository.findScheduleForDate(date, adm.getIpid(), ward).stream()
                .filter(m -> "DUE".equalsIgnoreCase(m.getActionStatus()))
                .count();

            String pName = adm.getPatient() != null
                ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
                : "";

            IpDailyRoundNote latestRound = null;
            if (roundRepository != null) {
                List<IpDailyRoundNote> rounds = roundRepository.search(adm.getIpid(), null);
                if (!rounds.isEmpty()) {
                    latestRound = rounds.get(0);
                }
            }

            String background = "Admitted " + adm.getAdmitDateTime().toLocalDate() + " · Diet: " + dietSummary;
            if (activeDiet != null && trimToNull(activeDiet.getAllergiesAndRestrictions()) != null) {
                background += " (Restrictions: " + activeDiet.getAllergiesAndRestrictions().trim() + ")";
            }
            if (latestRound != null) {
                background += " · Latest Round " + latestRound.getRoundCode() + " by " + latestRound.getDoctorName();
            }

            String assessmentText = lv != null
                ? ("Alert: " + lv.getAlertFlag() + " | " + formatVitalsSummary(lv))
                : "No vitals recorded yet";
            if (latestRound != null) {
                String roundAssess = trimToNull(latestRound.getAssessment());
                assessmentText += " · Round [" + latestRound.getSeverityFlag() + "]"
                    + (roundAssess != null ? ": " + roundAssess : "");
            }

            List<String> recParts = new ArrayList<>();
            if (latestRound != null && trimToNull(latestRound.getPlanAndAdvice()) != null) {
                recParts.add("Doctor Plan: " + latestRound.getPlanAndAdvice().trim());
            }
            if (pendingTasks > 0 || dueMeds > 0) {
                recParts.add(pendingTasks + " open care task(s), " + dueMeds + " due medication(s)");
            }
            String recommendationText = recParts.isEmpty() ? "Routine shift monitoring" : String.join(" | ", recParts);

            NursingHandoverItem item = new NursingHandoverItem();
            item.setHandover(handover);
            item.setIpAdmission(adm);
            item.setIpid(adm.getIpid());
            item.setBedNumber(adm.getBedNumber());
            item.setPatientName(pName);
            item.setDoctor(adm.getDoctor());
            item.setLatestVitalsSummary(formatVitalsSummary(lv));
            item.setActiveDietSummary(dietSummary);
            item.setPendingTasksCount(pendingTasks);
            item.setDueMedsCount((int) dueMeds);
            item.setSituation(adm.getSpecialization() + " under " + adm.getDoctor());
            item.setBackground(background);
            item.setAssessment(assessmentText);
            item.setRecommendation(recommendationText);
            handover.getItems().add(item);
        }
        handover.setCriticalCount(criticalCount);

        NursingShiftHandover saved = handoverRepository.save(handover);
        return ShiftHandoverResponse.from(saved);
    }

    @Transactional
    public ShiftHandoverResponse updateHandover(Long id, ShiftHandoverResponse.HandoverUpdateRequest req) {
        NursingShiftHandover handover = handoverRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover not found"));
        if ("ACKNOWLEDGED".equalsIgnoreCase(handover.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Acknowledged shift handover cannot be modified");
        }
        if (req.wardSummaryNotes() != null) {
            handover.setWardSummaryNotes(trimToNull(req.wardSummaryNotes()));
        }
        if (req.items() != null) {
            Map<Long, NursingHandoverItem> byId = new HashMap<>();
            for (NursingHandoverItem i : handover.getItems()) {
                byId.put(i.getId(), i);
            }
            for (ShiftHandoverResponse.HandoverItemPatch patch : req.items()) {
                NursingHandoverItem target = byId.get(patch.itemId());
                if (target == null) continue;
                if (patch.situation() != null) target.setSituation(trimToNull(patch.situation()));
                if (patch.background() != null) target.setBackground(trimToNull(patch.background()));
                if (patch.assessment() != null) target.setAssessment(trimToNull(patch.assessment()));
                if (patch.recommendation() != null) target.setRecommendation(trimToNull(patch.recommendation()));
            }
        }
        return ShiftHandoverResponse.from(handoverRepository.save(handover));
    }

    @Transactional
    public ShiftHandoverResponse submitHandover(Long id) {
        NursingShiftHandover handover = handoverRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover not found"));
        handover.setStatus("SUBMITTED");
        handover.setSubmittedAt(LocalDateTime.now());
        if (trimToNull(handover.getOutgoingNurse()) == null) {
            handover.setOutgoingNurse(SecurityUtils.currentUsernameOrSystem());
        }
        return ShiftHandoverResponse.from(handoverRepository.save(handover));
    }

    @Transactional
    public ShiftHandoverResponse acknowledgeHandover(Long id) {
        NursingShiftHandover handover = handoverRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Handover not found"));
        if ("DRAFT".equalsIgnoreCase(handover.getStatus())) {
            handover.setSubmittedAt(LocalDateTime.now());
        }
        handover.setStatus("ACKNOWLEDGED");
        handover.setIncomingNurse(SecurityUtils.currentUsernameOrSystem());
        handover.setAcknowledgedAt(LocalDateTime.now());
        return ShiftHandoverResponse.from(handoverRepository.save(handover));
    }

    // ---- 6. Closed-Loop Doctor Round & Diet Acknowledgements ----

    @Transactional
    public RoundAcknowledgeResponse acknowledgeRound(Long roundId, RoundAcknowledgeRequest req) {
        if (roundRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Round repository unavailable");
        }
        IpDailyRoundNote round = roundRepository.findById(roundId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Daily round note not found"));

        String actor = SecurityUtils.currentUsernameOrSystem();
        round.setNurseAcknowledged(true);
        round.setAcknowledgedByNurse(actor);
        round.setAcknowledgedAt(LocalDateTime.now());
        if (req != null && trimToNull(req.acknowledgementNotes()) != null) {
            round.setAcknowledgementNotes(trimToNull(req.acknowledgementNotes()));
        }
        IpDailyRoundNote savedRound = roundRepository.save(round);

        NursingTaskResponse createdTask = null;
        if (req != null && Boolean.TRUE.equals(req.createTask())) {
            String title = trimOrDefault(req.taskTitle(), "Follow doctor plan (" + savedRound.getRoundCode() + ")");
            if (title.length() > 200) title = title.substring(0, 200);
            String instructions = trimOrDefault(req.taskInstructions(), savedRound.getPlanAndAdvice());
            createdTask = createTask(new NursingTaskRequest(
                savedRound.getIpid(),
                null,
                trimOrDefault(req.taskCategory(), "DOCTOR_ORDER"),
                title,
                instructions,
                trimOrDefault(req.priority(), "CRITICAL".equalsIgnoreCase(savedRound.getSeverityFlag()) ? "STAT" : "URGENT"),
                "ONCE",
                req.dueAt() != null ? req.dueAt() : LocalDateTime.now().plusHours(1),
                actor,
                savedRound.getId(),
                savedRound.getDoctorName()
            ));
        }

        List<MedicationOrderResponse> syncedMedicationOrders = syncMarOrdersFromRound(savedRound);

        return new RoundAcknowledgeResponse(IpRoundResponse.from(savedRound), createdTask, syncedMedicationOrders);
    }

    @Transactional
    public IpDietOrderResponse acknowledgeDietOrder(Long dietId) {
        IpDietOrder diet = dietOrderRepository.findById(dietId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diet order not found"));
        diet.setNurseAcknowledged(true);
        diet.setAcknowledgedByNurse(SecurityUtils.currentUsernameOrSystem());
        diet.setAcknowledgedAt(LocalDateTime.now());
        return IpDietOrderResponse.from(dietOrderRepository.save(diet));
    }

    // ---- 7. Nursing Progress Notes (DAR), Invasive Lines & Discharge Clearance ----

    @Transactional(readOnly = true)
    public List<NursingProgressNoteResponse> listProgressNotes(String ipid, String wardName) {
        if (progressNoteRepository == null) return List.of();
        return progressNoteRepository.search(trimToNull(ipid), trimToNull(wardName)).stream()
            .map(NursingProgressNoteResponse::from)
            .toList();
    }

    @Transactional
    public NursingProgressNoteResponse createProgressNote(NursingProgressNoteRequest req) {
        if (progressNoteRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Progress note repository unavailable");
        }
        IpAdmission adm = requireAdmittedPatient(req.ipid());
        String noteType = trimOrDefault(req.noteType(), "DAR").toUpperCase();
        if (!Set.of("DAR", "FALL_ASSESSMENT", "WOUND", "EDUCATION").contains(noteType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported noteType: " + req.noteType());
        }
        NursingProgressNote note = new NursingProgressNote();
        note.setIpAdmission(adm);
        note.setIpid(adm.getIpid());
        note.setNoteType(noteType);
        note.setDataText(trimToNull(req.dataText()));
        note.setActionText(trimToNull(req.actionText()));
        note.setResponseText(trimToNull(req.responseText()));
        note.setMorseFallScore(req.morseFallScore());
        note.setBradenScore(req.bradenScore());
        note.setRecordedByNurse(SecurityUtils.currentUsernameOrSystem());
        note.setRecordedAt(req.recordedAt() != null ? req.recordedAt() : LocalDateTime.now());
        return NursingProgressNoteResponse.from(progressNoteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public List<NursingLineResponse> listLines(String ipid, String wardName, String status) {
        if (lineTrackerRepository == null) return List.of();
        return lineTrackerRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(NursingLineResponse::from)
            .toList();
    }

    @Transactional
    public NursingLineResponse createLine(NursingLineRequest req) {
        if (lineTrackerRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Line tracker repository unavailable");
        }
        IpAdmission adm = requireAdmittedPatient(req.ipid());
        String lineType = trimOrDefault(req.lineType(), "IV_CANNULA").toUpperCase();
        if (!Set.of("IV_CANNULA", "FOLEY_CATHETER", "RT_TUBE", "CENTRAL_LINE", "SURGICAL_DRAIN").contains(lineType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported lineType: " + req.lineType());
        }
        LocalDateTime insertedAt = req.insertedAt() != null ? req.insertedAt() : LocalDateTime.now();
        LocalDateTime dueAt = req.dueReplacementAt();
        if (dueAt == null && "IV_CANNULA".equals(lineType)) {
            dueAt = insertedAt.plusHours(72);
        }
        NursingLineTracker line = new NursingLineTracker();
        line.setIpAdmission(adm);
        line.setIpid(adm.getIpid());
        line.setLineType(lineType);
        line.setSite(trimToNull(req.site()));
        line.setGaugeOrSize(trimToNull(req.gaugeOrSize()));
        line.setInsertedAt(insertedAt);
        line.setDueReplacementAt(dueAt);
        line.setInsertedBy(SecurityUtils.currentUsernameOrSystem());
        line.setStatus("ACTIVE");
        line.setNotes(trimToNull(req.notes()));
        return NursingLineResponse.from(lineTrackerRepository.save(line));
    }

    @Transactional
    public NursingLineResponse removeLine(Long lineId, String notes) {
        if (lineTrackerRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Line tracker repository unavailable");
        }
        NursingLineTracker line = lineTrackerRepository.findById(lineId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invasive line record not found"));
        line.setStatus("REMOVED");
        line.setRemovedAt(LocalDateTime.now());
        line.setRemovedBy(SecurityUtils.currentUsernameOrSystem());
        if (trimToNull(notes) != null) {
            line.setNotes(trimToNull(notes));
        }
        return NursingLineResponse.from(lineTrackerRepository.save(line));
    }

    @Transactional
    public IpDischargeSummaryResponse completeNursingDischargeClearance(
        String ipid,
        NursingDischargeClearanceRequest req
    ) {
        if (dischargeSummaryRepository == null || dischargeSummaryService == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Discharge summary service unavailable");
        }
        IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));

        IpDischargeSummary summary = dischargeSummaryRepository.findByIpidWithAdmission(adm.getIpid())
            .orElseGet(() -> {
                IpDischargeSummary ds = new IpDischargeSummary();
                ds.setSummaryCode(nextCode("DS-", dischargeSummaryRepository.findMaxSummaryCodeByPrefix("DS-" + LocalDate.now().format(DATE)), dischargeSummaryRepository::existsBySummaryCode));
                ds.setIpAdmission(adm);
                ds.setIpid(adm.getIpid());
                ds.setPmrn(adm.getPmrn());
                ds.setStatus("DRAFT");
                ds.setAdmissionDiagnosis(adm.getProvisionalDiagnosis());
                return ds;
            });

        if ("FINALIZED".equalsIgnoreCase(summary.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Discharge summary is already FINALIZED");
        }

        if (req != null && (!Boolean.TRUE.equals(req.ivLinesRemoved())
            || !Boolean.TRUE.equals(req.finalVitalsRecorded())
            || !Boolean.TRUE.equals(req.medsAndDietExplained()))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "All bedside nursing discharge checklist items must be verified before clearance"
            );
        }

        String actor = SecurityUtils.currentUsernameOrSystem();
        summary.setNursingCleared(true);
        summary.setNursingClearedBy(actor);
        summary.setNursingClearedAt(LocalDateTime.now());
        if (req != null && trimToNull(req.remarks()) != null) {
            String prev = trimToNull(summary.getRemarks());
            String next = "Nursing Clearance: " + req.remarks().trim();
            summary.setRemarks(prev != null ? (prev + "\n" + next) : next);
        }
        if (summary.isNursingCleared() && summary.isBillingCleared() && summary.isPharmacyCleared()) {
            summary.setStatus("READY_FOR_DISCHARGE");
        }
        dischargeSummaryRepository.save(summary);
        return dischargeSummaryService.getByIpid(adm.getIpid());
    }

    // ---- Helpers ----

    private void ensureMarSlotsForDate(LocalDate targetDate, String ipidFilter, String wardFilter) {
        List<MedicationOrder> orders = medicationOrderRepository.search(ipidFilter, wardFilter, "ACTIVE");
        for (MedicationOrder mo : orders) {
            if (mo.getIpAdmission() != null && "ADMITTED".equalsIgnoreCase(mo.getIpAdmission().getStatus())) {
                ensureMarSlotsForOrder(mo, targetDate);
            }
        }
    }

    private void ensureMarSlotsForOrder(MedicationOrder mo, LocalDate targetDate) {
        if ("PRN".equalsIgnoreCase(mo.getFrequency()) || "SOS".equalsIgnoreCase(mo.getFrequency())) return;
        if (mo.getStartDate() != null && targetDate.isBefore(mo.getStartDate())) return;
        if (mo.getEndDate() != null && targetDate.isAfter(mo.getEndDate())) return;

        for (String rawSlot : mo.getScheduleTimes().split(",")) {
            String slot = rawSlot.trim();
            if (slot.isEmpty()) continue;
            if (marRepository.findByMedicationOrderIdAndScheduledDateAndScheduledTimeLabel(mo.getId(), targetDate, slot).isEmpty()) {
                MedicationAdministration log = new MedicationAdministration();
                log.setMedicationOrder(mo);
                log.setIpAdmission(mo.getIpAdmission());
                log.setIpid(mo.getIpid());
                log.setScheduledDate(targetDate);
                log.setScheduledTimeLabel(slot);
                log.setActionStatus("DUE");
                log.setPrn(false);
                marRepository.save(log);
            }
        }
    }

    private record ParsedRoundMed(
        String drugName,
        String dose,
        String route,
        String frequency,
        String instructions,
        Integer durationDays
    ) {}

    private List<MedicationOrderResponse> syncMarOrdersFromRound(IpDailyRoundNote round) {
        if (round == null || round.getIpAdmission() == null) return List.of();
        if (!"ADMITTED".equalsIgnoreCase(round.getIpAdmission().getStatus())) {
            return List.of();
        }

        List<MedicationOrderResponse> created = new ArrayList<>();
        String medicationsText = trimToNull(round.getMedications());
        if (medicationsText != null) {
            List<MedicationOrder> existingActive = new ArrayList<>(
                medicationOrderRepository.search(round.getIpid(), null, "ACTIVE")
            );
            LocalDate startDate = LocalDate.now();
            List<String> entries = splitMedicationEntries(medicationsText);
            for (String rawEntry : entries) {
                ParsedRoundMed parsed = parseMedicationEntry(rawEntry);
                if (parsed == null) continue;
                if (isDuplicateMedication(existingActive, parsed.drugName(), parsed.route())) {
                    continue;
                }
                LocalDate endDate = parsed.durationDays() != null && parsed.durationDays() >= 1
                    ? startDate.plusDays(parsed.durationDays() - 1L)
                    : null;
                String instr = parsed.instructions();
                String roundTag = "Round " + round.getRoundCode();
                String mergedInstructions = instr != null && !instr.isBlank()
                    ? instr + " (" + roundTag + ")"
                    : roundTag;
                if (mergedInstructions.length() > 600) {
                    mergedInstructions = mergedInstructions.substring(0, 600);
                }
                MedicationOrderResponse res = createMedicationOrder(new MedicationOrderRequest(
                    round.getIpid(),
                    parsed.drugName(),
                    parsed.dose(),
                    parsed.route(),
                    parsed.frequency(),
                    null,
                    round.getDoctorName(),
                    startDate,
                    endDate,
                    mergedInstructions
                ));
                created.add(res);
                MedicationOrder shadow = new MedicationOrder();
                shadow.setDrugName(res.drugName());
                shadow.setRoute(res.route());
                existingActive.add(shadow);
            }
        }

        ensureMarSlotsForDate(LocalDate.now(), round.getIpid(), null);
        return created;
    }

    private List<String> splitMedicationEntries(String rawText) {
        List<String> entries = new ArrayList<>();
        String[] majorSegments = rawText.split("\\r?\\n|;|\\|");
        for (String seg : majorSegments) {
            String[] commaParts = seg.split(",(?![^()]*\\))");
            for (String part : commaParts) {
                String cleaned = part.replaceFirst("^[\\s•\\-*\\d.)]+(?=[A-Za-z])", "").trim();
                if (!cleaned.isEmpty()) {
                    entries.add(cleaned);
                }
            }
        }
        return entries;
    }

    private ParsedRoundMed parseMedicationEntry(String rawEntry) {
        if (rawEntry == null) return null;
        String entry = rawEntry.trim();
        if (entry.length() < 2) return null;
        String lower = entry.toLowerCase(Locale.ROOT);
        if (Set.of("nil", "none", "n/a", "na", "-", "--", "no medications", "continue same").contains(lower)) {
            return null;
        }

        if (entry.contains("·")) {
            return parseBulletedMedicationEntry(entry);
        }

        Integer durationDays = null;
        Matcher durMatcher = DURATION_PATTERN.matcher(entry);
        if (durMatcher.find()) {
            String daysStr = durMatcher.group(1) != null ? durMatcher.group(1) : durMatcher.group(2);
            try {
                int d = Integer.parseInt(daysStr);
                if (d >= 1 && d <= 365) durationDays = d;
            } catch (NumberFormatException ignored) {}
            entry = (entry.substring(0, durMatcher.start()) + " " + entry.substring(durMatcher.end())).trim();
        }

        String frequency = null;
        String trailingInstructions = null;
        Matcher freqMatcher = FREQ_PATTERN.matcher(entry);
        int freqEnd = -1;
        while (freqMatcher.find()) {
            String token = normalizeFreqToken(freqMatcher.group(1));
            if (frequency == null || "SOS".equals(token)) {
                frequency = token;
            }
            freqEnd = freqMatcher.end();
        }
        if (frequency != null) {
            String beforeFreq = FREQ_PATTERN.matcher(entry.substring(0, Math.min(freqEnd, entry.length()))).replaceAll(" ");
            String afterFreq = freqEnd < entry.length() ? entry.substring(freqEnd).trim() : "";
            afterFreq = afterFreq.replaceFirst("^[,;:\\-–—/\\s]+", "").trim();
            if (!afterFreq.isEmpty()) {
                trailingInstructions = afterFreq;
            }
            entry = beforeFreq.trim();
        } else {
            Matcher phraseMatcher = FREQ_PHRASE_PATTERN.matcher(entry);
            if (phraseMatcher.find()) {
                String phrase = phraseMatcher.group(1).toLowerCase(Locale.ROOT);
                if (phrase.contains("once")) frequency = "OD";
                else if (phrase.contains("twice")) frequency = "BD";
                else if (phrase.contains("thrice")) frequency = "TID";
                else if (phrase.contains("bedtime")) frequency = "HS";
                else frequency = "SOS";
                entry = (entry.substring(0, phraseMatcher.start()) + " " + entry.substring(phraseMatcher.end())).trim();
            }
        }

        String route = null;
        Matcher routeMatcher = ROUTE_PATTERN.matcher(entry);
        if (routeMatcher.find()) {
            route = normalizeRouteToken(routeMatcher.group(1));
            entry = (entry.substring(0, routeMatcher.start()) + " " + entry.substring(routeMatcher.end())).trim();
        } else if (trailingInstructions != null) {
            Matcher tailRoute = ROUTE_PATTERN.matcher(trailingInstructions);
            if (tailRoute.find()) {
                route = normalizeRouteToken(tailRoute.group(1));
                trailingInstructions = (trailingInstructions.substring(0, tailRoute.start()) + " " + trailingInstructions.substring(tailRoute.end()))
                    .replaceAll("\\s+", " ")
                    .replaceFirst("^[,;:\\-–—/\\s]+", "")
                    .trim();
                if (trailingInstructions.isEmpty()) trailingInstructions = null;
            }
        }

        String dose = null;
        Matcher doseMatcher = DOSE_PATTERN.matcher(entry);
        if (doseMatcher.find()) {
            dose = doseMatcher.group(1).replaceAll("\\s+", " ").trim();
            entry = (entry.substring(0, doseMatcher.start()) + " " + entry.substring(doseMatcher.end())).trim();
        }

        String cleanedName = entry.replaceAll("\\s+", " ").replaceAll("^[-:,;\\s]+|[-:,;\\s]+$", "").trim();
        boolean hasFormPrefix = FORM_PREFIX_PATTERN.matcher(cleanedName).find();
        if (!hasFormPrefix && dose == null && frequency == null) {
            return null;
        }
        if (cleanedName.length() < 2) {
            return null;
        }
        if (cleanedName.length() > 180) {
            cleanedName = cleanedName.substring(0, 180).trim();
        }

        String resolvedRoute = route != null ? route : inferRouteFromDrug(cleanedName);
        String resolvedFreq = frequency != null ? frequency : "BD";
        String resolvedDose = dose != null ? dose : inferDoseFromDrug(cleanedName);
        if (resolvedDose.length() > 60) {
            resolvedDose = resolvedDose.substring(0, 60).trim();
        }

        return new ParsedRoundMed(cleanedName, resolvedDose, resolvedRoute, resolvedFreq, trailingInstructions, durationDays);
    }

    private ParsedRoundMed parseBulletedMedicationEntry(String entry) {
        String[] parts = entry.split("\\s*·\\s*");
        String drugName = parts.length > 0 ? parts[0].trim() : "";
        if (drugName.length() < 2) return null;
        if (drugName.length() > 180) drugName = drugName.substring(0, 180).trim();

        String dose = null;
        String route = null;
        String frequency = null;
        Integer durationDays = null;
        List<String> noteParts = new ArrayList<>();

        for (int i = 1; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.isEmpty()) continue;

            Matcher durMatcher = DURATION_PATTERN.matcher(part);
            if (durMatcher.find()) {
                String dStr = durMatcher.group(1) != null ? durMatcher.group(1) : durMatcher.group(2);
                try {
                    int d = Integer.parseInt(dStr);
                    if (d >= 1 && d <= 365) durationDays = d;
                } catch (NumberFormatException ignored) {}
                part = (part.substring(0, durMatcher.start()) + " " + part.substring(durMatcher.end())).trim();
            }

            Matcher freqMatcher = FREQ_PATTERN.matcher(part);
            if (frequency == null && freqMatcher.find()) {
                frequency = normalizeFreqToken(freqMatcher.group(1));
                part = (part.substring(0, freqMatcher.start()) + " " + part.substring(freqMatcher.end())).trim();
            }

            Matcher routeMatcher = ROUTE_PATTERN.matcher(part);
            if (route == null && routeMatcher.find()) {
                route = normalizeRouteToken(routeMatcher.group(1));
                part = (part.substring(0, routeMatcher.start()) + " " + part.substring(routeMatcher.end())).trim();
            }

            Matcher doseMatcher = DOSE_PATTERN.matcher(part);
            if (dose == null && doseMatcher.find()) {
                dose = doseMatcher.group(1).replaceAll("\\s+", " ").trim();
                part = (part.substring(0, doseMatcher.start()) + " " + part.substring(doseMatcher.end())).trim();
            }

            String rem = part.replaceAll("^[-:,;\\s]+|[-:,;\\s]+$", "").trim();
            if (!rem.isEmpty()) {
                noteParts.add(rem);
            }
        }

        String resolvedRoute = route != null ? route : inferRouteFromDrug(drugName);
        String resolvedFreq = frequency != null ? frequency : "BD";
        String resolvedDose = dose != null ? dose : inferDoseFromDrug(drugName);
        if (resolvedDose.length() > 60) resolvedDose = resolvedDose.substring(0, 60).trim();
        String instr = noteParts.isEmpty() ? null : String.join(" · ", noteParts);
        return new ParsedRoundMed(drugName, resolvedDose, resolvedRoute, resolvedFreq, instr, durationDays);
    }

    private boolean isDuplicateMedication(List<MedicationOrder> existingActive, String drugName, String route) {
        String fullKey = normalizeDrugKey(drugName, false);
        String baseKey = normalizeDrugKey(drugName, true);
        for (MedicationOrder existing : existingActive) {
            if (existing.getDrugName() == null) continue;
            if (fullKey.equals(normalizeDrugKey(existing.getDrugName(), false))) {
                return true;
            }
            if (!baseKey.isEmpty()
                && baseKey.equals(normalizeDrugKey(existing.getDrugName(), true))
                && route != null
                && route.equalsIgnoreCase(trimOrDefault(existing.getRoute(), "ORAL"))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeDrugKey(String name, boolean stripForm) {
        if (name == null) return "";
        String key = name.toLowerCase(Locale.ROOT);
        if (stripForm) {
            key = key.replaceFirst("^(?:tab|cap|inj|syp|syrup|susp|drops?|oint|cream|gel|neb|spray)\\.?\\s+", "");
        }
        return key.replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String normalizeFreqToken(String raw) {
        String f = raw.toUpperCase(Locale.ROOT);
        if ("TDS".equals(f)) return "TID";
        if ("PRN".equals(f)) return "SOS";
        return f;
    }

    private String normalizeRouteToken(String raw) {
        return switch (raw.toUpperCase(Locale.ROOT)) {
            case "PO" -> "ORAL";
            case "NEB", "NEBULIZATION" -> "INHALATION";
            case "EYE" -> "OPHTHALMIC";
            case "EAR" -> "OTIC";
            default -> raw.toUpperCase(Locale.ROOT);
        };
    }

    private String inferRouteFromDrug(String drugName) {
        String lower = drugName.toLowerCase(Locale.ROOT);
        if (lower.startsWith("inj") || lower.startsWith("iv ")) return "IV";
        if (lower.startsWith("neb") || lower.contains("inhaler") || lower.contains("respule")) return "INHALATION";
        if (lower.contains("nasal")) return "NASAL";
        if (lower.contains("eye drop") || lower.contains("ophth")) return "OPHTHALMIC";
        if (lower.startsWith("oint") || lower.startsWith("cream") || lower.startsWith("gel") || lower.contains("gargle")) return "TOPICAL";
        return "ORAL";
    }

    private String inferDoseFromDrug(String drugName) {
        String lower = drugName.toLowerCase(Locale.ROOT);
        if (lower.startsWith("tab")) return "1 Tab";
        if (lower.startsWith("cap")) return "1 Cap";
        if (lower.startsWith("syp") || lower.startsWith("syrup") || lower.startsWith("susp")) return "5 mL";
        if (lower.startsWith("drop")) return "2 Drops";
        return "As prescribed";
    }

    private String defaultScheduleTimes(String freq) {
        return switch (freq) {
            case "OD" -> "08:00";
            case "HS" -> "22:00";
            case "BD" -> "08:00,20:00";
            case "TDS", "TID" -> "08:00,14:00,20:00";
            case "QID" -> "06:00,12:00,18:00,23:00";
            case "Q4H" -> "06:00,10:00,14:00,18:00,22:00,02:00";
            case "Q6H" -> "06:00,12:00,18:00,24:00";
            case "Q8H" -> "06:00,14:00,22:00";
            case "Q12H" -> "08:00,20:00";
            case "STAT" -> LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case "PRN", "SOS" -> "SOS";
            default -> "08:00,20:00";
        };
    }

    private String evaluateAlertFlag(NursingVitalsRequest r) {
        boolean critical =
            (r.spo2Pct() != null && r.spo2Pct() < 90)
            || (r.bpSystolic() != null && (r.bpSystolic() >= 180 || r.bpSystolic() < 85))
            || (r.pulseBpm() != null && (r.pulseBpm() >= 130 || r.pulseBpm() < 45))
            || (r.tempF() != null && (r.tempF().compareTo(new BigDecimal("103.0")) >= 0 || r.tempF().compareTo(new BigDecimal("95.0")) <= 0))
            || (r.bloodSugarMgDl() != null && (r.bloodSugarMgDl() < 60 || r.bloodSugarMgDl() >= 350));
        if (critical) return "CRITICAL";

        boolean warning =
            (r.spo2Pct() != null && r.spo2Pct() < 94)
            || (r.bpSystolic() != null && (r.bpSystolic() >= 150 || r.bpSystolic() < 95))
            || (r.pulseBpm() != null && (r.pulseBpm() >= 110 || r.pulseBpm() < 55))
            || (r.tempF() != null && r.tempF().compareTo(new BigDecimal("100.4")) >= 0)
            || (r.bloodSugarMgDl() != null && r.bloodSugarMgDl() >= 220);
        return warning ? "WARNING" : "NORMAL";
    }

    private int computeMewsScore(NursingVitalsRequest r) {
        int score = 0;
        if (r.respRate() != null) {
            int rr = r.respRate();
            if (rr < 9 || rr >= 30) score += 3;
            else if (rr >= 21) score += 2;
            else if (rr >= 15) score += 1;
        }
        if (r.pulseBpm() != null) {
            int hr = r.pulseBpm();
            if (hr <= 40 || hr >= 130) score += 3;
            else if (hr >= 111) score += 2;
            else if (hr <= 50 || hr >= 101) score += 1;
        }
        if (r.bpSystolic() != null) {
            int sbp = r.bpSystolic();
            if (sbp <= 70 || sbp >= 200) score += 3;
            else if (sbp <= 80) score += 2;
            else if (sbp <= 100) score += 1;
        }
        if (r.tempF() != null) {
            double t = r.tempF().doubleValue();
            if (t <= 95.0 || t >= 101.3) score += 2;
        }
        if (r.spo2Pct() != null) {
            int spo2 = r.spo2Pct();
            if (spo2 <= 91) score += 3;
            else if (spo2 <= 93) score += 2;
            else if (spo2 <= 95) score += 1;
        }
        if (r.gcsScore() != null) {
            int gcs = r.gcsScore();
            if (gcs <= 8) score += 3;
            else if (gcs <= 12) score += 2;
            else if (gcs <= 14) score += 1;
        }
        return score;
    }

    private String formatVitalsSummary(NursingVitalsRecord v) {
        if (v == null) return "No vitals logged";
        List<String> parts = new ArrayList<>();
        if (v.getTempF() != null) parts.add("T:" + v.getTempF() + "°F");
        if (v.getPulseBpm() != null) parts.add("P:" + v.getPulseBpm());
        if (v.getBpSystolic() != null && v.getBpDiastolic() != null) {
            parts.add("BP:" + v.getBpSystolic() + "/" + v.getBpDiastolic());
        }
        if (v.getSpo2Pct() != null) parts.add("SpO2:" + v.getSpo2Pct() + "%");
        if (v.getRespRate() != null) parts.add("RR:" + v.getRespRate());
        return parts.isEmpty() ? "Logged at " + v.getRecordedAt().toLocalTime() : String.join(" | ", parts);
    }

    private String detectCurrentShift() {
        int hour = LocalDateTime.now().getHour();
        if (hour >= 7 && hour < 14) return "MORNING";
        if (hour >= 14 && hour < 21) return "EVENING";
        return "NIGHT";
    }

    private IpAdmission requireAdmittedPatient(String ipid) {
        IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
        if (!"ADMITTED".equalsIgnoreCase(adm.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient is not currently ADMITTED: " + ipid);
        }
        return adm;
    }

    private String nextCode(String basePrefix, Optional<String> maxCode, Predicate<String> existsCheck) {
        String fullPrefix = basePrefix + LocalDate.now().format(DATE);
        if (sequenceService != null) {
            return sequenceService.nextDailyCode(fullPrefix, () -> maxCode, existsCheck, 4);
        }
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

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String trimOrDefault(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }
}
