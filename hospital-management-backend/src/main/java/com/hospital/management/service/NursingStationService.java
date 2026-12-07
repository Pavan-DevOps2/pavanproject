package com.hospital.management.service;

import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanRequest;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingDashboardResponse;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.ShiftHandoverResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.NursingCarePlan;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingHandoverItem;
import com.hospital.management.entity.NursingShiftHandover;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingShiftHandoverRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.security.SecurityUtils;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

@Service
public class NursingStationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> TASK_STATUSES = Set.of("PENDING", "IN_PROGRESS", "COMPLETED", "MISSED", "CANCELLED");
    private static final Set<String> MAR_ACTIONS = Set.of("GIVEN", "HELD", "REFUSED", "MISSED");
    private static final Set<String> SHIFTS = Set.of("MORNING", "EVENING", "NIGHT");

    private final IpAdmissionRepository admissionRepository;
    private final IpDietOrderRepository dietOrderRepository;
    private final NursingCarePlanRepository carePlanRepository;
    private final NursingCareTaskRepository careTaskRepository;
    private final MedicationOrderRepository medicationOrderRepository;
    private final MedicationAdministrationRepository marRepository;
    private final NursingVitalsRecordRepository vitalsRepository;
    private final NursingShiftHandoverRepository handoverRepository;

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
                alertFlag
            ));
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
    public synchronized NursingCarePlanResponse createCarePlan(NursingCarePlanRequest r) {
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
    public synchronized MedicationOrderResponse createMedicationOrder(MedicationOrderRequest r) {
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
        log.setScheduledTimeLabel("PRN-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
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
        rec.setRecordedByNurse(SecurityUtils.currentUsernameOrSystem());
        rec.setNotes(trimToNull(r.notes()));

        return NursingVitalsResponse.from(vitalsRepository.save(rec));
    }

    // ---- 5. Handover & Shift Reports ----

    @Transactional(readOnly = true)
    public List<ShiftHandoverResponse> listHandovers(String wardName, String status) {
        return handoverRepository.search(trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(ShiftHandoverResponse::from)
            .toList();
    }

    @Transactional
    public synchronized ShiftHandoverResponse generateOrGetHandover(LocalDate shiftDate, String shiftType, String wardName) {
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
            item.setBackground("Admitted " + adm.getAdmitDateTime().toLocalDate() + " · Diet: " + dietSummary);
            item.setAssessment(lv != null ? ("Alert: " + lv.getAlertFlag() + " | " + formatVitalsSummary(lv)) : "No vitals recorded yet");
            item.setRecommendation(pendingTasks > 0 || dueMeds > 0
                ? (pendingTasks + " open care task(s), " + dueMeds + " due medication(s)")
                : "Routine shift monitoring");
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
        if ("PRN".equalsIgnoreCase(mo.getFrequency())) return;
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

    private String defaultScheduleTimes(String freq) {
        return switch (freq) {
            case "OD" -> "08:00";
            case "HS" -> "22:00";
            case "BD" -> "08:00,20:00";
            case "TDS" -> "08:00,14:00,20:00";
            case "QID" -> "06:00,12:00,18:00,23:00";
            case "STAT" -> LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case "PRN" -> "PRN";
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
