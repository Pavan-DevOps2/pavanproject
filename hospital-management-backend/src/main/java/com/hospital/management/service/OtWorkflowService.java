package com.hospital.management.service;

import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OpBillRequest;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.OtDtos.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.hospital.management.service.OtMasterService.trimToNull;

@Service
public class OtWorkflowService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_ENCOUNTERS = Set.of("IP", "OP");
    private static final Set<String> VALID_PRIORITIES = Set.of("ELECTIVE", "URGENT", "EMERGENCY");
    private static final Set<String> VALID_CASE_STATUSES = Set.of(
        "REQUESTED", "SCHEDULED", "PRE_OP_HOLDING", "IN_OT", "SURGERY_STARTED",
        "SURGERY_COMPLETED", "RECOVERY_PACU", "TRANSFERRED_TO_WARD", "POSTPONED", "CANCELLED"
    );
    private static final Set<String> VALID_CONSUMABLE_TYPES = Set.of("MEDICINE", "CONSUMABLE", "IMPLANT", "EQUIPMENT");

    private final OtSurgeryCaseRepository caseRepository;
    private final OtRoomRepository roomRepository;
    private final OtProcedureMasterRepository procedureRepository;
    private final OtEquipmentMasterRepository equipmentRepository;
    private final OtPacAssessmentRepository pacRepository;
    private final OtPreopClearanceRepository preopRepository;
    private final OtSafetyChecklistRepository whoRepository;
    private final OtAnesthesiaRecordRepository anesthesiaRepository;
    private final OtOperativeNoteRepository operativeNoteRepository;
    private final OtCaseConsumableRepository consumableRepository;
    private final PatientRepository patientRepository;
    private final IpAdmissionRepository ipAdmissionRepository;
    private final OpConsultationRepository consultationRepository;
    private final IdSequenceService idSequenceService;

    private LabOrderRepository labOrderRepository;
    private RadiologyOrderRepository radiologyOrderRepository;
    private BbBloodRequestRepository bloodRequestRepository;
    private IpDietOrderRepository dietOrderRepository;
    private IpAdvanceRepository ipAdvanceRepository;
    private MedicineMasterRepository medicineRepository;
    private MedicineStockBatchRepository batchRepository;
    private MedicineStockMovementRepository movementRepository;
    private ServiceMasterRepository serviceRepository;
    private MedicationOrderRepository medicationOrderRepository;
    private NursingLineTrackerRepository lineTrackerRepository;
    private ObjectProvider<IpBillingService> ipBillingServiceProvider;
    private ObjectProvider<OpBillingService> opBillingServiceProvider;
    private ObjectProvider<LabOrderService> labOrderServiceProvider;

    public OtWorkflowService(
        OtSurgeryCaseRepository caseRepository,
        OtRoomRepository roomRepository,
        OtProcedureMasterRepository procedureRepository,
        OtEquipmentMasterRepository equipmentRepository,
        OtPacAssessmentRepository pacRepository,
        OtPreopClearanceRepository preopRepository,
        OtSafetyChecklistRepository whoRepository,
        OtAnesthesiaRecordRepository anesthesiaRepository,
        OtOperativeNoteRepository operativeNoteRepository,
        OtCaseConsumableRepository consumableRepository,
        PatientRepository patientRepository,
        IpAdmissionRepository ipAdmissionRepository,
        OpConsultationRepository consultationRepository,
        IdSequenceService idSequenceService
    ) {
        this.caseRepository = caseRepository;
        this.roomRepository = roomRepository;
        this.procedureRepository = procedureRepository;
        this.equipmentRepository = equipmentRepository;
        this.pacRepository = pacRepository;
        this.preopRepository = preopRepository;
        this.whoRepository = whoRepository;
        this.anesthesiaRepository = anesthesiaRepository;
        this.operativeNoteRepository = operativeNoteRepository;
        this.consumableRepository = consumableRepository;
        this.patientRepository = patientRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
        this.consultationRepository = consultationRepository;
        this.idSequenceService = idSequenceService;
    }

    @Autowired(required = false) public void setLabOrderRepository(LabOrderRepository r) { this.labOrderRepository = r; }
    @Autowired(required = false) public void setRadiologyOrderRepository(RadiologyOrderRepository r) { this.radiologyOrderRepository = r; }
    @Autowired(required = false) public void setBloodRequestRepository(BbBloodRequestRepository r) { this.bloodRequestRepository = r; }
    @Autowired(required = false) public void setDietOrderRepository(IpDietOrderRepository r) { this.dietOrderRepository = r; }
    @Autowired(required = false) public void setIpAdvanceRepository(IpAdvanceRepository r) { this.ipAdvanceRepository = r; }
    @Autowired(required = false) public void setMedicineRepository(MedicineMasterRepository r) { this.medicineRepository = r; }
    @Autowired(required = false) public void setBatchRepository(MedicineStockBatchRepository r) { this.batchRepository = r; }
    @Autowired(required = false) public void setMovementRepository(MedicineStockMovementRepository r) { this.movementRepository = r; }
    @Autowired(required = false) public void setServiceRepository(ServiceMasterRepository r) { this.serviceRepository = r; }
    @Autowired(required = false) public void setMedicationOrderRepository(MedicationOrderRepository r) { this.medicationOrderRepository = r; }
    @Autowired(required = false) public void setLineTrackerRepository(NursingLineTrackerRepository r) { this.lineTrackerRepository = r; }
    @Autowired(required = false) public void setIpBillingServiceProvider(ObjectProvider<IpBillingService> p) { this.ipBillingServiceProvider = p; }
    @Autowired(required = false) public void setOpBillingServiceProvider(ObjectProvider<OpBillingService> p) { this.opBillingServiceProvider = p; }
    @Autowired(required = false) public void setLabOrderServiceProvider(ObjectProvider<LabOrderService> p) { this.labOrderServiceProvider = p; }

    // ---- Dashboard & Search ----

    @Transactional(readOnly = true)
    public OtDashboardResponse getDashboard(LocalDate date, String patientSource) {
        LocalDate target = date != null ? date : LocalDate.now();
        String source = SecurityUtils.resolveReportSource(patientSource != null ? patientSource : "ALL");
        List<OtRoomResponse> rooms = roomRepository.search(null, false).stream()
            .map(OtRoomResponse::from)
            .toList();
        List<OtSurgeryCase> cases = caseRepository.searchCases(null, target, target, null, null, null, source);
        List<OtSurgeryCaseSummary> summaries = toSummaryList(cases);

        long totalScheduled = cases.stream().filter(c -> !"CANCELLED".equals(c.getStatus()) && !"POSTPONED".equals(c.getStatus())).count();
        long requestedPending = cases.stream().filter(c -> "REQUESTED".equals(c.getStatus())).count();
        long inPreOpHolding = cases.stream().filter(c -> "PRE_OP_HOLDING".equals(c.getStatus())).count();
        long inOtRunning = cases.stream().filter(c -> "IN_OT".equals(c.getStatus()) || "SURGERY_STARTED".equals(c.getStatus())).count();
        long inPacuRecovery = cases.stream().filter(c -> "RECOVERY_PACU".equals(c.getStatus())).count();
        long completedToday = cases.stream().filter(c -> "SURGERY_COMPLETED".equals(c.getStatus()) || "TRANSFERRED_TO_WARD".equals(c.getStatus())).count();
        long emergencyCases = cases.stream().filter(c -> "EMERGENCY".equals(c.getPriority())).count();
        long cancelledOrPostponed = cases.stream().filter(c -> "CANCELLED".equals(c.getStatus()) || "POSTPONED".equals(c.getStatus())).count();

        return new OtDashboardResponse(
            target,
            totalScheduled,
            requestedPending,
            inPreOpHolding,
            inOtRunning,
            inPacuRecovery,
            completedToday,
            emergencyCases,
            cancelledOrPostponed,
            rooms,
            summaries
        );
    }

    @Transactional(readOnly = true)
    public LabPageResponse<OtSurgeryCaseSummary> listCases(
        String q,
        LocalDate fromDate,
        LocalDate toDate,
        Long roomId,
        String status,
        String encounterType,
        String patientSource,
        int page,
        int size
    ) {
        String source = SecurityUtils.resolveReportSource(patientSource != null ? patientSource : "ALL");
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Order.desc("scheduledDate"), Sort.Order.desc("id"))
        );
        Page<OtSurgeryCase> pageData = caseRepository.searchCasesPage(
            trimToNull(q),
            fromDate,
            toDate,
            roomId,
            trimToNull(status),
            trimToNull(encounterType),
            source,
            pageable
        );
        List<OtSurgeryCaseSummary> mapped = toSummaryList(pageData.getContent());
        return new LabPageResponse<>(
            mapped,
            pageData.getNumber(),
            pageData.getSize(),
            pageData.getTotalElements(),
            pageData.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public OtSurgeryCaseDetail getCaseDetail(Long id) {
        OtSurgeryCase sc = caseRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + id));
        return buildCaseDetail(sc);
    }

    @Transactional(readOnly = true)
    public List<OtSurgeryCaseSummary> listCasesByIpid(String ipid) {
        return toSummaryList(caseRepository.findByIpidDetailed(ipid));
    }

    // ---- Create & Schedule ----

    @Transactional
    public OtSurgeryCaseDetail createCase(OtCaseCreateRequest req) {
        String encounter = req.encounterType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_ENCOUNTERS.contains(encounter)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be IP or OP");
        }
        String laterality = trimToNull(req.laterality()) != null ? req.laterality().trim() : "NA";
        String priority = trimToNull(req.priority()) != null ? req.priority().trim().toUpperCase(Locale.ROOT) : "ELECTIVE";
        if (!VALID_PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid priority: " + req.priority());
        }

        Patient patient;
        IpAdmission admission = null;
        OpConsultation consultation = null;
        String ipid = trimToNull(req.ipid());
        String opid = trimToNull(req.opid());
        String wardName = null;
        String bedNumber = null;
        String dataSource = "ACTUAL";

        if ("IP".equals(encounter)) {
            if (req.ipAdmissionId() != null) {
                admission = ipAdmissionRepository.findById(req.ipAdmissionId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
            } else if (ipid != null) {
                final String targetIpid = ipid;
                admission = ipAdmissionRepository.findByIpidWithPatient(targetIpid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + targetIpid));
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID or IP admission is required for IP surgery");
            }
            if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot book OT for a cancelled IP admission");
            }
            patient = admission.getPatient();
            ipid = admission.getIpid();
            opid = admission.getOpid();
            wardName = admission.getWardName();
            bedNumber = admission.getBedNumber();
            if (admission.getDataSource() != null) dataSource = admission.getDataSource();
        } else {
            if (req.patientId() != null) {
                patient = patientRepository.findById(req.patientId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
            } else if (trimToNull(req.pmrn()) != null) {
                patient = patientRepository.findByPmrn(req.pmrn().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found: " + req.pmrn()));
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient ID or UHID is required");
            }
            if (opid != null) {
                consultation = consultationRepository.findByOpid(opid).orElse(null);
            } else {
                opid = patient.getOpid();
            }
            if (patient.getDataSource() != null) dataSource = patient.getDataSource();
        }

        OtProcedureMaster proc = null;
        if (req.procedureId() != null) {
            proc = procedureRepository.findById(req.procedureId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT procedure not found"));
        }

        int duration = req.estimatedDurationMinutes() != null
            ? req.estimatedDurationMinutes()
            : (proc != null && proc.getDefaultDurationMinutes() != null ? proc.getDefaultDurationMinutes() : 90);

        OtRoom room = null;
        if (req.otRoomId() != null) {
            room = roomRepository.findById(req.otRoomId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT room not found"));
        }

        LocalDate schedDate = req.scheduledDate();
        LocalDateTime schedStart = req.scheduledStart();
        LocalDateTime schedEnd = null;
        if (schedStart != null) {
            schedDate = schedStart.toLocalDate();
            schedEnd = schedStart.plusMinutes(duration);
        } else if (schedDate == null) {
            schedDate = LocalDate.now();
        }

        if (room != null && schedStart != null && !"EMERGENCY".equals(priority)) {
            assertNoScheduleConflict(room, 0L, schedStart, schedEnd, req.primarySurgeon().trim());
        }

        OtSurgeryCase sc = new OtSurgeryCase();
        sc.setOtCaseNo(nextOtCaseNo(LocalDate.now()));
        sc.setEncounterType(encounter);
        sc.setPatient(patient);
        sc.setPmrn(patient.getPmrn());
        sc.setIpAdmission(admission);
        sc.setIpid(ipid);
        sc.setWardName(wardName);
        sc.setBedNumber(bedNumber);
        sc.setConsultation(consultation);
        sc.setOpid(opid);
        sc.setProcedure(proc);
        sc.setProcedureCode(proc != null ? proc.getProcedureCode() : null);
        sc.setProcedureName(req.procedureName().trim());
        sc.setSecondaryProcedures(trimToNull(req.secondaryProcedures()));
        sc.setSpecialty(req.specialty().trim());
        sc.setLaterality(laterality);
        sc.setPriority(priority);
        if (room != null) {
            sc.setOtRoom(room);
            sc.setOtRoomCode(room.getRoomCode());
            sc.setOtRoomName(room.getRoomName());
        }
        sc.setScheduledDate(schedDate);
        sc.setScheduledStart(schedStart);
        sc.setScheduledEnd(schedEnd);
        sc.setEstimatedDurationMinutes(duration);
        sc.setPrimarySurgeon(req.primarySurgeon().trim());
        sc.setAssistantSurgeon(trimToNull(req.assistantSurgeon()));
        sc.setAnesthetist(trimToNull(req.anesthetist()));
        sc.setScrubNurse(trimToNull(req.scrubNurse()));
        sc.setCirculatingNurse(trimToNull(req.circulatingNurse()));
        sc.setRequiredEquipment(trimToNull(req.requiredEquipment()));
        sc.setBloodRequirementNotes(trimToNull(req.bloodRequirementNotes()));
        sc.setPreOpDiagnosis(trimToNull(req.preOpDiagnosis()) != null
            ? trimToNull(req.preOpDiagnosis())
            : (admission != null ? admission.getProvisionalDiagnosis() : null));
        sc.setNpoInstruction(trimToNull(req.npoInstruction()) != null
            ? trimToNull(req.npoInstruction())
            : (proc != null ? proc.getPrepInstructions() : "NPO 6 hours prior to surgery"));
        sc.setRemarks(trimToNull(req.remarks()));
        sc.setStatus(room != null && schedStart != null ? "SCHEDULED" : "REQUESTED");
        String billingMode = trimToNull(req.billingMode()) != null
            ? req.billingMode().trim().toUpperCase(Locale.ROOT)
            : (proc != null ? proc.getBillingMode() : "PACKAGE");
        sc.setBillingMode(billingMode);
        sc.setPostToBilling(req.postToBilling() == null || req.postToBilling());
        sc.setBillingStatus(sc.isPostToBilling() ? "UNBILLED" : "FREE");
        sc.setDataSource(dataSource);

        OtSurgeryCase saved = caseRepository.save(sc);
        return buildCaseDetail(saved);
    }

    @Transactional
    public OtSurgeryCaseDetail scheduleCase(Long id, OtCaseScheduleRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + id));
        if ("CANCELLED".equals(sc.getStatus()) || "TRANSFERRED_TO_WARD".equals(sc.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot reschedule a " + sc.getStatus() + " case");
        }
        OtRoom room = roomRepository.findById(req.otRoomId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT room not found"));

        int duration = req.estimatedDurationMinutes() != null
            ? req.estimatedDurationMinutes()
            : (sc.getEstimatedDurationMinutes() != null ? sc.getEstimatedDurationMinutes() : 90);
        LocalDateTime start = req.scheduledStart();
        LocalDateTime end = start.plusMinutes(duration);
        String surgeon = trimToNull(req.primarySurgeon()) != null ? req.primarySurgeon().trim() : sc.getPrimarySurgeon();

        if (!Boolean.TRUE.equals(req.emergencyOverride()) && !"EMERGENCY".equals(sc.getPriority())) {
            assertNoScheduleConflict(room, sc.getId(), start, end, surgeon);
        }

        sc.setOtRoom(room);
        sc.setOtRoomCode(room.getRoomCode());
        sc.setOtRoomName(room.getRoomName());
        sc.setScheduledDate(start.toLocalDate());
        sc.setScheduledStart(start);
        sc.setScheduledEnd(end);
        sc.setEstimatedDurationMinutes(duration);
        sc.setPrimarySurgeon(surgeon);
        if (req.assistantSurgeon() != null) sc.setAssistantSurgeon(trimToNull(req.assistantSurgeon()));
        if (req.anesthetist() != null) sc.setAnesthetist(trimToNull(req.anesthetist()));
        if (req.scrubNurse() != null) sc.setScrubNurse(trimToNull(req.scrubNurse()));
        if (req.circulatingNurse() != null) sc.setCirculatingNurse(trimToNull(req.circulatingNurse()));
        if ("REQUESTED".equals(sc.getStatus()) || "POSTPONED".equals(sc.getStatus())) {
            sc.setStatus("SCHEDULED");
        }
        return buildCaseDetail(caseRepository.save(sc));
    }

    @Transactional
    public OtSurgeryCaseDetail cancelOrPostponeCase(Long id, OtCaseCancelRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + id));
        String action = req.action().trim().toUpperCase(Locale.ROOT);
        if (!"CANCELLED".equals(action) && !"POSTPONED".equals(action)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Action must be CANCELLED or POSTPONED");
        }
        if ("SURGERY_COMPLETED".equals(sc.getStatus()) || "TRANSFERRED_TO_WARD".equals(sc.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel/postpone a completed case");
        }
        sc.setStatus(action);
        sc.setCancellationReason(req.reason().trim());
        sc.setCancelledBy(SecurityUtils.currentUsernameOrSystem());
        sc.setCancelledAt(LocalDateTime.now());
        if (sc.getOtRoom() != null && "IN_USE".equals(sc.getOtRoom().getStatus())) {
            sc.getOtRoom().setStatus("AVAILABLE");
            roomRepository.save(sc.getOtRoom());
        }
        return buildCaseDetail(caseRepository.save(sc));
    }

    @Transactional
    public OtSurgeryCaseDetail updateCaseStatus(Long id, OtCaseStatusRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + id));
        String nextStatus = req.status().trim().toUpperCase(Locale.ROOT);
        if (!VALID_CASE_STATUSES.contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OT status: " + nextStatus);
        }

        boolean override = Boolean.TRUE.equals(req.emergencyOverride()) || "EMERGENCY".equals(sc.getPriority());
        OtPacAssessment pac = pacRepository.findBySurgeryCaseId(id).orElse(null);
        OtPreopClearance preop = preopRepository.findBySurgeryCaseId(id).orElse(null);
        OtSafetyChecklist who = whoRepository.findBySurgeryCaseId(id).orElse(null);

        if ("IN_OT".equals(nextStatus) && !override) {
            List<String> missing = new ArrayList<>();
            if (pac == null || (!"FIT".equals(pac.getFitnessStatus())
                && !"FIT_WITH_HIGH_RISK".equals(pac.getFitnessStatus())
                && !"NORMAL".equals(pac.getFitnessStatus())
                && !"MODERATE".equals(pac.getFitnessStatus())
                && !"HIGH_RISK".equals(pac.getFitnessStatus()))) {
                missing.add("PAC Fitness");
            }
            if (preop == null || !preop.isSurgicalConsentSigned() || !preop.isAnesthesiaConsentSigned()) {
                missing.add("Surgical & Anesthesia Consents");
            }
            if (preop == null || !preop.isNpoVerified()) {
                missing.add("NPO Verification");
            }
            if (!missing.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pre-Op safety gate blocked wheel-in. Missing: " + String.join(", ", missing)
                        + " (use Emergency Override if life-saving)"
                );
            }
        }

        if ("SURGERY_STARTED".equals(nextStatus) && !override) {
            if (who == null || !who.isSignInCompleted() || !who.isTimeOutCompleted()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "WHO Surgical Safety Checklist (Sign In & Time Out) must be completed before skin incision"
                );
            }
        }

        if (("RECOVERY_PACU".equals(nextStatus) || "TRANSFERRED_TO_WARD".equals(nextStatus)) && !override) {
            if (who == null || !who.isSignOutCompleted() || !who.isCountReconciled()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "WHO Sign Out & Sponge/Instrument/Needle count reconciliation must be completed before OT exit"
                );
            }
        }

        if (override && trimToNull(req.overrideReason()) != null && preop != null) {
            preop.setEmergencyOverride(true);
            preop.setOverrideReason(req.overrideReason().trim());
            preopRepository.save(preop);
        }

        LocalDateTime now = LocalDateTime.now();
        OtAnesthesiaRecord anesth = getOrInitAnesthesia(sc);
        OtOperativeNote opNote = getOrInitOperativeNote(sc);

        switch (nextStatus) {
            case "PRE_OP_HOLDING" -> {
                if (anesth.getHoldingArrivedAt() == null) anesth.setHoldingArrivedAt(now);
            }
            case "IN_OT" -> {
                if (anesth.getWheelInAt() == null) anesth.setWheelInAt(now);
                if (sc.getOtRoom() != null) {
                    sc.getOtRoom().setStatus("IN_USE");
                    roomRepository.save(sc.getOtRoom());
                }
            }
            case "SURGERY_STARTED" -> {
                if (anesth.getIncisionAt() == null) anesth.setIncisionAt(now);
            }
            case "SURGERY_COMPLETED" -> {
                if (anesth.getClosureAt() == null) anesth.setClosureAt(now);
                if (sc.getOtRoom() != null) {
                    sc.getOtRoom().setStatus("CLEANING");
                    roomRepository.save(sc.getOtRoom());
                }
            }
            case "RECOVERY_PACU" -> {
                if (anesth.getWheelOutAt() == null) anesth.setWheelOutAt(now);
                if (opNote.getPacuArrivedAt() == null) opNote.setPacuArrivedAt(now);
                if ("PENDING".equals(opNote.getPacuDischargeStatus())) opNote.setPacuDischargeStatus("IN_PACU");
                if (sc.getOtRoom() != null && "IN_USE".equals(sc.getOtRoom().getStatus())) {
                    sc.getOtRoom().setStatus("CLEANING");
                    roomRepository.save(sc.getOtRoom());
                }
            }
            case "TRANSFERRED_TO_WARD" -> {
                if (opNote.getPacuDischargedAt() == null) opNote.setPacuDischargedAt(now);
                if ("IN_PACU".equals(opNote.getPacuDischargeStatus()) || "PENDING".equals(opNote.getPacuDischargeStatus())) {
                    opNote.setPacuDischargeStatus("CLEARED_TO_WARD");
                    opNote.setPacuDischargedBy(SecurityUtils.currentUsernameOrSystem());
                }
            }
            default -> {}
        }

        anesthesiaRepository.save(anesth);
        operativeNoteRepository.save(opNote);
        sc.setStatus(nextStatus);
        return buildCaseDetail(caseRepository.save(sc));
    }

    // ---- Clinical Records: PAC, Pre-Op, WHO, Anesthesia, Operative Note, PACU ----

    @Transactional
    public OtSurgeryCaseDetail savePacAssessment(Long caseId, OtPacRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtPacAssessment pac = pacRepository.findBySurgeryCaseId(caseId).orElseGet(() -> {
            OtPacAssessment p = new OtPacAssessment();
            p.setSurgeryCase(sc);
            return p;
        });
        pac.setAsaGrade(req.asaGrade().trim().toUpperCase(Locale.ROOT));
        pac.setMallampatiGrade(req.mallampatiGrade().trim().toUpperCase(Locale.ROOT));
        pac.setWeightKg(trimToNull(req.weightKg()));
        pac.setHeightCm(trimToNull(req.heightCm()));
        pac.setBpSystolic(req.bpSystolic());
        pac.setBpDiastolic(req.bpDiastolic());
        pac.setPulseBpm(req.pulseBpm());
        pac.setSpo2Pct(req.spo2Pct());
        pac.setRespiratoryRate(req.respiratoryRate());
        pac.setAirwayNotes(trimToNull(req.airwayNotes()));
        pac.setComorbidities(trimToNull(req.comorbidities()));
        pac.setCurrentMedications(trimToNull(req.currentMedications()));
        pac.setAllergiesVerified(Boolean.TRUE.equals(req.allergiesVerified()));
        pac.setAllergyDetails(trimToNull(req.allergyDetails()));
        pac.setNpoHours(req.npoHours() != null ? req.npoHours() : 8);
        pac.setPlannedAnesthesia(trimToNull(req.plannedAnesthesia()) != null
            ? req.plannedAnesthesia().trim().toUpperCase(Locale.ROOT)
            : "GA");
        pac.setPreMedicationOrders(trimToNull(req.preMedicationOrders()));
        pac.setFitnessStatus(req.fitnessStatus().trim().toUpperCase(Locale.ROOT));
        pac.setHighRiskNotes(trimToNull(req.highRiskNotes()));
        pac.setAssessedBy(SecurityUtils.currentUsernameOrSystem());
        pac.setAssessedAt(LocalDateTime.now());
        pacRepository.save(pac);
        return buildCaseDetail(sc);
    }

    @Transactional
    public OtSurgeryCaseDetail savePreopClearance(Long caseId, OtPreopClearanceRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtPreopClearance c = preopRepository.findBySurgeryCaseId(caseId).orElseGet(() -> {
            OtPreopClearance nc = new OtPreopClearance();
            nc.setSurgeryCase(sc);
            return nc;
        });
        if (req.surgicalConsentSigned() != null) c.setSurgicalConsentSigned(req.surgicalConsentSigned());
        if (req.anesthesiaConsentSigned() != null) c.setAnesthesiaConsentSigned(req.anesthesiaConsentSigned());
        if (req.highRiskConsentSigned() != null) c.setHighRiskConsentSigned(req.highRiskConsentSigned());
        if (req.bloodConsentSigned() != null) c.setBloodConsentSigned(req.bloodConsentSigned());
        if (req.consentSignatory() != null) c.setConsentSignatory(trimToNull(req.consentSignatory()));
        if (req.consentRelation() != null) c.setConsentRelation(trimToNull(req.consentRelation()));
        if (req.consentWitness() != null) c.setConsentWitness(trimToNull(req.consentWitness()));
        if ((c.isSurgicalConsentSigned() || c.isAnesthesiaConsentSigned()) && c.getConsentSignedAt() == null) {
            c.setConsentSignedAt(LocalDateTime.now());
        }
        if (req.siteMarked() != null) c.setSiteMarked(req.siteMarked());
        if (req.siteMarkedBy() != null) c.setSiteMarkedBy(trimToNull(req.siteMarkedBy()));
        if (req.npoVerified() != null) c.setNpoVerified(req.npoVerified());
        if (req.skinPrepDone() != null) c.setSkinPrepDone(req.skinPrepDone());
        if (req.jewelryDenturesRemoved() != null) c.setJewelryDenturesRemoved(req.jewelryDenturesRemoved());
        if (req.idBandVerified() != null) c.setIdBandVerified(req.idBandVerified());
        if (req.ivAccessPatent() != null) c.setIvAccessPatent(req.ivAccessPatent());
        if (req.preOpAntibioticGiven() != null) c.setPreOpAntibioticGiven(req.preOpAntibioticGiven());
        if (req.preOpAntibioticName() != null) c.setPreOpAntibioticName(trimToNull(req.preOpAntibioticName()));
        if (req.labCleared() != null) c.setLabCleared(req.labCleared());
        if (req.radiologyCleared() != null) c.setRadiologyCleared(req.radiologyCleared());
        if (req.bloodReserved() != null) c.setBloodReserved(req.bloodReserved());
        if (req.billingCleared() != null) c.setBillingCleared(req.billingCleared());
        if (req.emergencyOverride() != null) c.setEmergencyOverride(req.emergencyOverride());
        if (req.overrideReason() != null) c.setOverrideReason(trimToNull(req.overrideReason()));
        if (req.remarks() != null) c.setRemarks(trimToNull(req.remarks()));
        if (Boolean.TRUE.equals(req.markWardCleared())) {
            if (!Boolean.TRUE.equals(req.emergencyOverride())
                && (!c.isSurgicalConsentSigned()
                    || !c.isAnesthesiaConsentSigned()
                    || !c.isHighRiskConsentSigned()
                    || !c.isBloodConsentSigned())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All informed consent checkboxes (Surgical, Anesthesia, High-Risk, Blood Transfusion) are mandatory before ward clearance"
                );
            }
            c.setWardNurseClearedBy(SecurityUtils.currentUsernameOrSystem());
            c.setWardNurseClearedAt(LocalDateTime.now());
        }
        preopRepository.save(c);
        return buildCaseDetail(sc);
    }

    @Transactional
    public OtSurgeryCaseDetail saveWhoChecklist(Long caseId, OtWhoChecklistRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtSafetyChecklist w = whoRepository.findBySurgeryCaseId(caseId).orElseGet(() -> {
            OtSafetyChecklist nw = new OtSafetyChecklist();
            nw.setSurgeryCase(sc);
            return nw;
        });
        String actor = SecurityUtils.currentUsernameOrSystem();

        if (req.signInIdentityConsentConfirmed() != null) w.setSignInIdentityConsentConfirmed(req.signInIdentityConsentConfirmed());
        if (req.signInSiteMarkedConfirmed() != null) w.setSignInSiteMarkedConfirmed(req.signInSiteMarkedConfirmed());
        if (req.signInAnesthesiaMachineChecked() != null) w.setSignInAnesthesiaMachineChecked(req.signInAnesthesiaMachineChecked());
        if (req.signInPulseOximeterOn() != null) w.setSignInPulseOximeterOn(req.signInPulseOximeterOn());
        if (req.signInAllergyChecked() != null) w.setSignInAllergyChecked(req.signInAllergyChecked());
        if (req.signInAirwayRiskChecked() != null) w.setSignInAirwayRiskChecked(req.signInAirwayRiskChecked());
        if (req.signInBloodLossRiskChecked() != null) w.setSignInBloodLossRiskChecked(req.signInBloodLossRiskChecked());
        if (req.signInCompleted() != null) {
            w.setSignInCompleted(req.signInCompleted());
            if (req.signInCompleted() && w.getSignInAt() == null) {
                w.setSignInBy(actor);
                w.setSignInAt(LocalDateTime.now());
            }
        }

        if (req.timeOutTeamIntroduced() != null) w.setTimeOutTeamIntroduced(req.timeOutTeamIntroduced());
        if (req.timeOutPatientSiteConfirmed() != null) w.setTimeOutPatientSiteConfirmed(req.timeOutPatientSiteConfirmed());
        if (req.timeOutCriticalEventsReviewed() != null) w.setTimeOutCriticalEventsReviewed(req.timeOutCriticalEventsReviewed());
        if (req.timeOutAntibioticWithin60Min() != null) w.setTimeOutAntibioticWithin60Min(req.timeOutAntibioticWithin60Min());
        if (req.timeOutImagingDisplayed() != null) w.setTimeOutImagingDisplayed(req.timeOutImagingDisplayed());
        if (req.timeOutCssdSterilityVerified() != null) w.setTimeOutCssdSterilityVerified(req.timeOutCssdSterilityVerified());
        if (req.timeOutCompleted() != null) {
            w.setTimeOutCompleted(req.timeOutCompleted());
            if (req.timeOutCompleted() && w.getTimeOutAt() == null) {
                w.setTimeOutBy(actor);
                w.setTimeOutAt(LocalDateTime.now());
            }
        }

        if (req.signOutProcedureRecorded() != null) w.setSignOutProcedureRecorded(req.signOutProcedureRecorded());
        if (req.signOutEquipmentIssuesChecked() != null) w.setSignOutEquipmentIssuesChecked(req.signOutEquipmentIssuesChecked());
        if (req.signOutRecoveryConcernsReviewed() != null) w.setSignOutRecoveryConcernsReviewed(req.signOutRecoveryConcernsReviewed());
        if (req.signOutSpecimensLabeled() != null) w.setSignOutSpecimensLabeled(req.signOutSpecimensLabeled());
        if (req.spongeCountInitial() != null) w.setSpongeCountInitial(req.spongeCountInitial());
        if (req.spongeCountAdded() != null) w.setSpongeCountAdded(req.spongeCountAdded());
        if (req.spongeCountFinal() != null) w.setSpongeCountFinal(req.spongeCountFinal());
        if (req.instrumentCountInitial() != null) w.setInstrumentCountInitial(req.instrumentCountInitial());
        if (req.instrumentCountAdded() != null) w.setInstrumentCountAdded(req.instrumentCountAdded());
        if (req.instrumentCountFinal() != null) w.setInstrumentCountFinal(req.instrumentCountFinal());
        if (req.needleCountInitial() != null) w.setNeedleCountInitial(req.needleCountInitial());
        if (req.needleCountAdded() != null) w.setNeedleCountAdded(req.needleCountAdded());
        if (req.needleCountFinal() != null) w.setNeedleCountFinal(req.needleCountFinal());
        if (req.countReconciled() != null) w.setCountReconciled(req.countReconciled());
        if (req.countDiscrepancyNotes() != null) w.setCountDiscrepancyNotes(trimToNull(req.countDiscrepancyNotes()));
        if (req.signOutCompleted() != null) {
            w.setSignOutCompleted(req.signOutCompleted());
            if (req.signOutCompleted() && w.getSignOutAt() == null) {
                w.setSignOutBy(actor);
                w.setSignOutAt(LocalDateTime.now());
            }
        }
        whoRepository.save(w);
        return buildCaseDetail(sc);
    }

    @Transactional
    public OtSurgeryCaseDetail saveAnesthesiaRecord(Long caseId, OtAnesthesiaRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtAnesthesiaRecord a = getOrInitAnesthesia(sc);
        a.setAnesthesiaType(req.anesthesiaType().trim().toUpperCase(Locale.ROOT));
        if (req.anesthetistName() != null) a.setAnesthetistName(trimToNull(req.anesthetistName()));
        if (req.calledFromWardAt() != null) a.setCalledFromWardAt(req.calledFromWardAt());
        if (req.holdingArrivedAt() != null) a.setHoldingArrivedAt(req.holdingArrivedAt());
        if (req.wheelInAt() != null) a.setWheelInAt(req.wheelInAt());
        if (req.inductionAt() != null) a.setInductionAt(req.inductionAt());
        if (req.intubationAt() != null) a.setIntubationAt(req.intubationAt());
        if (req.incisionAt() != null) a.setIncisionAt(req.incisionAt());
        if (req.closureAt() != null) a.setClosureAt(req.closureAt());
        if (req.extubationAt() != null) a.setExtubationAt(req.extubationAt());
        if (req.wheelOutAt() != null) a.setWheelOutAt(req.wheelOutAt());
        if (req.roomCleanedAt() != null) {
            a.setRoomCleanedAt(req.roomCleanedAt());
            if (sc.getOtRoom() != null && "CLEANING".equals(sc.getOtRoom().getStatus())) {
                sc.getOtRoom().setStatus("AVAILABLE");
                roomRepository.save(sc.getOtRoom());
            }
        }
        a.setAirwayDevice(trimToNull(req.airwayDevice()));
        a.setEttSize(trimToNull(req.ettSize()));
        a.setInductionAgents(trimToNull(req.inductionAgents()));
        a.setMaintenanceAgents(trimToNull(req.maintenanceAgents()));
        a.setRegionalBlockDetails(trimToNull(req.regionalBlockDetails()));
        if (req.ivFluidsMl() != null) a.setIvFluidsMl(req.ivFluidsMl());
        if (req.estimatedBloodLossMl() != null) a.setEstimatedBloodLossMl(req.estimatedBloodLossMl());
        if (req.urineOutputMl() != null) a.setUrineOutputMl(req.urineOutputMl());
        if (req.bloodUnitsTransfused() != null) a.setBloodUnitsTransfused(req.bloodUnitsTransfused());
        if (req.vitalsTimelineJson() != null) a.setVitalsTimelineJson(trimToNull(req.vitalsTimelineJson()));
        a.setIntraOpDrugsNotes(trimToNull(req.intraOpDrugsNotes()));
        a.setIntraOpComplications(trimToNull(req.intraOpComplications()));
        if (Boolean.TRUE.equals(req.signRecord())) {
            a.setAnesthetistSignedBy(SecurityUtils.currentUsernameOrSystem());
            a.setAnesthetistSignedAt(LocalDateTime.now());
        }
        anesthesiaRepository.save(a);
        return buildCaseDetail(sc);
    }

    @Transactional
    public OtSurgeryCaseDetail saveOperativeNote(Long caseId, OtOperativeNoteRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtOperativeNote n = getOrInitOperativeNote(sc);
        if (req.preOpDiagnosis() != null) n.setPreOpDiagnosis(trimToNull(req.preOpDiagnosis()));
        if (req.postOpDiagnosis() != null) n.setPostOpDiagnosis(trimToNull(req.postOpDiagnosis()));
        if (req.procedurePerformed() != null) n.setProcedurePerformed(trimToNull(req.procedurePerformed()));
        if (req.surgeonName() != null) n.setSurgeonName(trimToNull(req.surgeonName()));
        if (req.assistantName() != null) n.setAssistantName(trimToNull(req.assistantName()));
        if (req.scrubNurseName() != null) n.setScrubNurseName(trimToNull(req.scrubNurseName()));
        if (req.circulatingNurseName() != null) n.setCirculatingNurseName(trimToNull(req.circulatingNurseName()));
        if (req.incisionType() != null) n.setIncisionType(trimToNull(req.incisionType()));
        if (req.intraOpFindings() != null) n.setIntraOpFindings(trimToNull(req.intraOpFindings()));
        if (req.operativeSteps() != null) n.setOperativeSteps(trimToNull(req.operativeSteps()));
        if (req.closureDetails() != null) n.setClosureDetails(trimToNull(req.closureDetails()));
        if (req.drainsPlaced() != null) n.setDrainsPlaced(trimToNull(req.drainsPlaced()));
        if (req.specimensSent() != null) n.setSpecimensSent(trimToNull(req.specimensSent()));
        if (req.intraOpComplications() != null) n.setIntraOpComplications(trimToNull(req.intraOpComplications()));
        if (req.postOpInstructions() != null) n.setPostOpInstructions(trimToNull(req.postOpInstructions()));

        if (req.histopathLabTestId() != null && n.getHistopathLabOrderNo() == null && labOrderServiceProvider != null) {
            LabOrderService labService = labOrderServiceProvider.getIfAvailable();
            if (labService != null) {
                LabOrderResponse lo = labService.createOrder(new LabOrderCreateRequest(
                    sc.getEncounterType(),
                    sc.getPatient().getId(),
                    sc.getOpid(),
                    sc.getIpAdmission() != null ? sc.getIpAdmission().getId() : null,
                    sc.getIpid(),
                    n.getSurgeonName() != null ? n.getSurgeonName() : sc.getPrimarySurgeon(),
                    "ROUTINE",
                    "IP".equals(sc.getEncounterType()) ? "UNBILLED" : "UNBILLED",
                    sc.getOtCaseNo(),
                    "IP".equals(sc.getEncounterType()),
                    "Intra-op specimen from " + sc.getOtCaseNo() + ": " + (n.getSpecimensSent() != null ? n.getSpecimensSent() : sc.getProcedureName()),
                    List.of(req.histopathLabTestId())
                ));
                n.setHistopathLabOrderNo(lo.labOrderNo());
            }
        }

        if (Boolean.TRUE.equals(req.signNote())) {
            n.setSurgeonSignedBy(SecurityUtils.currentUsernameOrSystem());
            n.setSurgeonSignedAt(LocalDateTime.now());
        }
        operativeNoteRepository.save(n);
        return buildCaseDetail(sc);
    }

    @Transactional
    public OtSurgeryCaseDetail savePacuRecovery(Long caseId, OtPacuRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        OtOperativeNote n = getOrInitOperativeNote(sc);
        if (n.getPacuArrivedAt() == null) n.setPacuArrivedAt(LocalDateTime.now());
        if (req.pacuBed() != null) n.setPacuBed(trimToNull(req.pacuBed()));
        if (req.pacuActivityScore() != null) n.setPacuActivityScore(req.pacuActivityScore());
        if (req.pacuActivityOther() != null) n.setPacuActivityOther(trimToNull(req.pacuActivityOther()));
        if (req.pacuRespirationScore() != null) n.setPacuRespirationScore(req.pacuRespirationScore());
        if (req.pacuRespirationOther() != null) n.setPacuRespirationOther(trimToNull(req.pacuRespirationOther()));
        if (req.pacuCirculationScore() != null) n.setPacuCirculationScore(req.pacuCirculationScore());
        if (req.pacuConsciousnessScore() != null) n.setPacuConsciousnessScore(req.pacuConsciousnessScore());
        if (req.pacuConsciousnessOther() != null) n.setPacuConsciousnessOther(trimToNull(req.pacuConsciousnessOther()));
        if (req.pacuSpo2Score() != null) n.setPacuSpo2Score(req.pacuSpo2Score());
        int total = (n.getPacuActivityScore() != null ? n.getPacuActivityScore() : 0)
            + (n.getPacuRespirationScore() != null ? n.getPacuRespirationScore() : 0)
            + (n.getPacuCirculationScore() != null ? n.getPacuCirculationScore() : 0)
            + (n.getPacuConsciousnessScore() != null ? n.getPacuConsciousnessScore() : 0)
            + (n.getPacuSpo2Score() != null ? n.getPacuSpo2Score() : 0);
        n.setPacuAldreteTotal(total);
        if (req.pacuPainVas() != null) n.setPacuPainVas(req.pacuPainVas());
        if (req.pacuVitalsNotes() != null) n.setPacuVitalsNotes(trimToNull(req.pacuVitalsNotes()));
        if (req.pacuPonv() != null) n.setPacuPonv(req.pacuPonv());
        if (trimToNull(req.pacuDischargeStatus()) != null) {
            String ds = req.pacuDischargeStatus().trim().toUpperCase(Locale.ROOT);
            if (("CLEARED_TO_WARD".equals(ds) || "TRANSFERRED_ICU".equals(ds)) && total < 8) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Aldrete Recovery Score is " + total + "/10 (minimum 8/10 required for PACU discharge)"
                );
            }
            n.setPacuDischargeStatus(ds);
            if ("CLEARED_TO_WARD".equals(ds) || "TRANSFERRED_ICU".equals(ds)) {
                n.setPacuDischargedBy(SecurityUtils.currentUsernameOrSystem());
                n.setPacuDischargedAt(LocalDateTime.now());
                sc.setStatus("TRANSFERRED_TO_WARD");
                caseRepository.save(sc);
            }
        }

        // Push post-op orders into IP Nursing MAR, Diet & Invasive Line Tracker
        if (Boolean.TRUE.equals(req.pushPostOpOrders()) && !n.isPostOpOrdersPushed() && sc.getIpAdmission() != null) {
            IpAdmission adm = sc.getIpAdmission();
            if (Boolean.TRUE.equals(req.npoPostOp()) && dietOrderRepository != null) {
                IpDietOrder diet = new IpDietOrder();
                diet.setDietCode("DIET-OT-" + sc.getId() + "-" + System.currentTimeMillis() % 10000);
                diet.setIpAdmission(adm);
                diet.setIpid(adm.getIpid());
                diet.setPmrn(adm.getPmrn());
                diet.setDietType(trimToNull(req.postOpDietType()) != null ? req.postOpDietType().trim().toUpperCase(Locale.ROOT) : "NPO");
                diet.setNpo(true);
                diet.setOrderedBy(sc.getPrimarySurgeon());
                diet.setStartDateTime(LocalDateTime.now());
                diet.setStatus("ACTIVE");
                diet.setInstructions("Post-Op NPO from " + sc.getOtCaseNo() + ": " + (n.getPostOpInstructions() != null ? n.getPostOpInstructions() : "Monitor bowel sounds"));
                dietOrderRepository.save(diet);
            }
            if (trimToNull(req.postOpAnalgesicDrug()) != null && medicationOrderRepository != null) {
                MedicationOrder mo = new MedicationOrder();
                mo.setOrderCode("MED-OT-" + sc.getId() + "-" + System.currentTimeMillis() % 10000);
                mo.setIpAdmission(adm);
                mo.setIpid(adm.getIpid());
                mo.setPmrn(adm.getPmrn());
                mo.setDrugName(req.postOpAnalgesicDrug().trim());
                mo.setDose(trimToNull(req.postOpAnalgesicDose()) != null ? req.postOpAnalgesicDose().trim() : "1 Dose");
                mo.setRoute(trimToNull(req.postOpAnalgesicRoute()) != null ? req.postOpAnalgesicRoute().trim().toUpperCase(Locale.ROOT) : "IV");
                mo.setFrequency(trimToNull(req.postOpAnalgesicFreq()) != null ? req.postOpAnalgesicFreq().trim().toUpperCase(Locale.ROOT) : "BD");
                mo.setScheduleTimes("08:00,20:00");
                mo.setOrderedByDoctor(sc.getPrimarySurgeon());
                mo.setStartDate(LocalDate.now());
                mo.setInstructions("Post-Op Analgesia/Antibiotic from " + sc.getOtCaseNo());
                mo.setStatus("ACTIVE");
                medicationOrderRepository.save(mo);
            }
            if (trimToNull(req.postOpDrainLineType()) != null && lineTrackerRepository != null) {
                NursingLineTracker line = new NursingLineTracker();
                line.setIpAdmission(adm);
                line.setIpid(adm.getIpid());
                line.setLineType(req.postOpDrainLineType().trim().toUpperCase(Locale.ROOT));
                line.setSite(trimToNull(req.postOpDrainSite()) != null ? req.postOpDrainSite().trim() : "Surgical Site");
                line.setInsertedAt(LocalDateTime.now());
                line.setInsertedBy(sc.getPrimarySurgeon());
                line.setStatus("ACTIVE");
                line.setNotes("Placed during " + sc.getOtCaseNo());
                lineTrackerRepository.save(line);
            }
            n.setPostOpOrdersPushed(true);
        }

        operativeNoteRepository.save(n);
        return buildCaseDetail(sc);
    }

    // ---- Consumables, Implants & Pharmacy Stock Deduction ----

    @Transactional
    public OtSurgeryCaseDetail addConsumable(Long caseId, OtConsumableRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        String itemType = req.itemType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_CONSUMABLE_TYPES.contains(itemType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid item type: " + req.itemType());
        }

        MedicineMaster med = null;
        MedicineStockBatch usedBatch = null;
        OtEquipmentMaster equip = null;
        String code = trimToNull(req.itemCode());
        BigDecimal unitPrice = req.unitPrice();

        if (req.medicineId() != null && medicineRepository != null) {
            med = medicineRepository.findById(req.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
            if (code == null) code = med.getItemCode();
            if (unitPrice.compareTo(BigDecimal.ZERO) == 0 && med.getDefaultSaleRate() != null) {
                unitPrice = med.getDefaultSaleRate();
            }
            if (Boolean.TRUE.equals(req.deductPharmacyStock()) && batchRepository != null && movementRepository != null) {
                List<MedicineStockBatch> batches = batchRepository.findFefoAvailableBatches(med.getId(), LocalDate.now());
                int remaining = req.quantity();
                int totalAvail = batches.stream().mapToInt(MedicineStockBatch::getAvailableQty).sum();
                if (totalAvail < remaining) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient pharmacy stock for " + med.getName() + " (available: " + totalAvail + ", requested: " + remaining + ")"
                    );
                }
                for (MedicineStockBatch b : batches) {
                    if (remaining <= 0) break;
                    int take = Math.min(remaining, b.getAvailableQty());
                    b.setAvailableQty(b.getAvailableQty() - take);
                    batchRepository.save(b);
                    usedBatch = b;

                    MedicineStockMovement mov = new MedicineStockMovement();
                    mov.setMedicine(med);
                    mov.setBatch(b);
                    mov.setMovementType("OT_ISSUE");
                    mov.setQtyChange(-take);
                    mov.setBalanceAfter(b.getAvailableQty());
                    mov.setReferenceCode(sc.getOtCaseNo());
                    mov.setRemarks("Issued in OT for " + sc.getProcedureName());
                    movementRepository.save(mov);
                    remaining -= take;
                }
            }
        }

        if (req.equipmentId() != null) {
            equip = equipmentRepository.findById(req.equipmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT equipment not found"));
            if (code == null) code = equip.getEquipmentCode();
        }

        OtCaseConsumable c = new OtCaseConsumable();
        c.setSurgeryCase(sc);
        c.setItemType(itemType);
        c.setMedicine(med);
        c.setBatch(usedBatch);
        c.setEquipment(equip);
        c.setItemCode(code);
        c.setItemName(req.itemName().trim());
        c.setLotSerialNo(trimToNull(req.lotSerialNo()));
        c.setUdiCode(trimToNull(req.udiCode()));
        c.setManufacturer(trimToNull(req.manufacturer()));
        c.setQuantity(req.quantity());
        c.setUnitPrice(unitPrice);
        c.setTotalAmount(unitPrice.multiply(BigDecimal.valueOf(req.quantity())).setScale(2, RoundingMode.HALF_UP));
        c.setRemarks(trimToNull(req.remarks()));
        consumableRepository.save(c);

        return buildCaseDetail(sc);
    }

    // ---- OT Billing Posting (IP Ledger & OP Day-Care Bill) ----

    @Transactional
    public OtBillingPostResponse postBilling(Long caseId, OtBillingPostRequest req) {
        OtSurgeryCase sc = caseRepository.findDetailedById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT surgery case not found: " + caseId));
        if ("BILLED".equalsIgnoreCase(sc.getBillingStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "OT charges already posted: " + sc.getBillRefNo());
        }
        if ("CANCELLED".equalsIgnoreCase(sc.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot post billing for a cancelled OT case");
        }

        String mode = req != null && trimToNull(req.billingMode()) != null
            ? req.billingMode().trim().toUpperCase(Locale.ROOT)
            : sc.getBillingMode();
        BigDecimal discount = req != null && req.discountAmount() != null ? req.discountAmount() : BigDecimal.ZERO;

        List<OtCaseConsumable> consumables = consumableRepository.findBySurgeryCaseIdDetailed(sc.getId());
        BigDecimal totalPosted = BigDecimal.ZERO;
        int chargesCount = 0;
        String billRef;

        if ("IP".equals(sc.getEncounterType())) {
            if (sc.getIpAdmission() == null || ipBillingServiceProvider == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP admission or billing service unavailable");
            }
            IpBillingService ipBilling = ipBillingServiceProvider.getObject();
            IpAdmission adm = sc.getIpAdmission();
            ServiceMaster linkedSvc = sc.getProcedureCode() != null && serviceRepository != null
                ? serviceRepository.findByCodeIgnoreCase(sc.getProcedureCode()).orElse(null)
                : null;

            BigDecimal baseRate = resolveProcedureRateForIp(sc.getProcedure(), linkedSvc, adm);
            if (req != null && req.overridePackageAmount() != null) {
                baseRate = req.overridePackageAmount();
            }

            if (!"ITEMIZED".equals(mode)) {
                IpBillingLedgerResponse ledger = ipBilling.postCharge(new IpChargeRequest(
                    adm.getId(),
                    linkedSvc != null ? linkedSvc.getId() : null,
                    "OT Surgery (" + mode + "): " + sc.getProcedureName() + " (" + sc.getOtCaseNo() + ")",
                    sc.getProcedureCode() != null ? sc.getProcedureCode() : sc.getOtCaseNo(),
                    "Surgery & Operation Theater",
                    1,
                    baseRate,
                    discount,
                    "OT",
                    null,
                    sc.getPriority()
                ));
                totalPosted = totalPosted.add(baseRate.subtract(discount).max(BigDecimal.ZERO));
                chargesCount++;
                billRef = "IP-OT-" + sc.getOtCaseNo();
                if (!ledger.charges().isEmpty()) {
                    billRef = "CHG-" + ledger.charges().get(0).id();
                }
            } else {
                // ITEMIZED: Surgeon Fee + Assistant Fee + Anesthetist Fee + OT Room Fee
                BigDecimal surgeonFee = req != null && req.surgeonFee() != null
                    ? req.surgeonFee()
                    : baseRate.multiply(sc.getProcedure() != null ? sc.getProcedure().getSurgeonFeePercent() : new BigDecimal("45.00"))
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                BigDecimal assistantFee = req != null && req.assistantFee() != null ? req.assistantFee() : BigDecimal.ZERO;
                BigDecimal anesthetistFee = req != null && req.anesthetistFee() != null
                    ? req.anesthetistFee()
                    : baseRate.multiply(sc.getProcedure() != null ? sc.getProcedure().getAnesthetistFeePercent() : new BigDecimal("20.00"))
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                BigDecimal roomFee = req != null && req.otRoomFee() != null
                    ? req.otRoomFee()
                    : computeOtRoomFee(sc);

                record LineFee(String desc, String code, BigDecimal amt) {}
                List<LineFee> lines = List.of(
                    new LineFee("Surgeon Fee - " + sc.getPrimarySurgeon() + " (" + sc.getOtCaseNo() + ")", "OT-SURG", surgeonFee),
                    new LineFee("Assistant Surgeon Fee (" + sc.getOtCaseNo() + ")", "OT-ASST", assistantFee),
                    new LineFee("Anesthetist Fee" + (sc.getAnesthetist() != null ? " - " + sc.getAnesthetist() : "") + " (" + sc.getOtCaseNo() + ")", "OT-ANESTH", anesthetistFee),
                    new LineFee("OT Suite & Equipment Usage (" + sc.getOtCaseNo() + ")", "OT-SUITE", roomFee)
                );
                for (LineFee lf : lines) {
                    if (lf.amt().compareTo(BigDecimal.ZERO) > 0) {
                        ipBilling.postCharge(new IpChargeRequest(
                            adm.getId(), null, lf.desc(), lf.code(), "Surgery & Operation Theater",
                            1, lf.amt(), BigDecimal.ZERO, "OT", null, sc.getPriority()
                        ));
                        totalPosted = totalPosted.add(lf.amt());
                        chargesCount++;
                    }
                }
                billRef = "IP-OT-" + sc.getOtCaseNo();
            }

            // Post unbilled consumables / implants
            for (OtCaseConsumable cons : consumables) {
                if (cons.getBilledChargeId() != null || cons.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) continue;
                IpBillingLedgerResponse ledger = ipBilling.postCharge(new IpChargeRequest(
                    adm.getId(),
                    null,
                    "OT " + cons.getItemType() + ": " + cons.getItemName()
                        + (cons.getLotSerialNo() != null ? " [Lot: " + cons.getLotSerialNo() + "]" : "")
                        + " (" + sc.getOtCaseNo() + ")",
                    cons.getItemCode() != null ? cons.getItemCode() : "OT-CONS",
                    "OT Consumables & Implants",
                    cons.getQuantity(),
                    cons.getUnitPrice(),
                    BigDecimal.ZERO,
                    "OT",
                    null,
                    sc.getPriority()
                ));
                if (!ledger.charges().isEmpty()) {
                    cons.setBilledChargeId(ledger.charges().get(0).id());
                    consumableRepository.save(cons);
                }
                totalPosted = totalPosted.add(cons.getTotalAmount());
                chargesCount++;
            }
        } else {
            // OP Day-Care / Minor OT
            if (opBillingServiceProvider == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "OP billing service unavailable");
            }
            OpBillingService opBilling = opBillingServiceProvider.getObject();
            ServiceMaster linkedSvc = sc.getProcedureCode() != null && serviceRepository != null
                ? serviceRepository.findByCodeIgnoreCase(sc.getProcedureCode()).orElse(null)
                : null;
            BigDecimal opRate = req != null && req.overridePackageAmount() != null
                ? req.overridePackageAmount()
                : (sc.getProcedure() != null ? sc.getProcedure().getOpRate() : new BigDecimal("2500.00"));
            List<OpBillRequest.OpBillItemRequest> items = new ArrayList<>();
            items.add(new OpBillRequest.OpBillItemRequest(
                linkedSvc != null ? linkedSvc.getId() : null,
                "OT Procedure: " + sc.getProcedureName() + " (" + sc.getOtCaseNo() + ")",
                sc.getProcedureCode(),
                "Surgery & Operation Theater",
                1,
                opRate,
                discount,
                null,
                null,
                null
            ));
            totalPosted = opRate.subtract(discount).max(BigDecimal.ZERO);
            for (OtCaseConsumable cons : consumables) {
                if (cons.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) continue;
                items.add(new OpBillRequest.OpBillItemRequest(
                    null,
                    "OT " + cons.getItemType() + ": " + cons.getItemName(),
                    cons.getItemCode(),
                    "OT Consumables & Implants",
                    cons.getQuantity(),
                    cons.getUnitPrice(),
                    BigDecimal.ZERO,
                    null,
                    null,
                    null
                ));
                totalPosted = totalPosted.add(cons.getTotalAmount());
            }
            String payMode = req != null && trimToNull(req.paymentMode()) != null ? req.paymentMode().trim().toUpperCase(Locale.ROOT) : "CASH";
            OpBillResponse opBill = opBilling.createBill(new OpBillRequest(
                sc.getPatient().getId(),
                sc.getOpid(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                totalPosted,
                payMode,
                sc.getOtCaseNo(),
                "Day-Care / Minor OT Bill for " + sc.getOtCaseNo(),
                items
            ));
            billRef = opBill.billNo();
            chargesCount = items.size();
        }

        sc.setBillingMode(mode);
        sc.setBillingStatus("BILLED");
        sc.setBillRefNo(billRef);
        sc.setBilledAmount(totalPosted);
        caseRepository.save(sc);

        return new OtBillingPostResponse(sc.getOtCaseNo(), mode, "BILLED", billRef, totalPosted, chargesCount);
    }

    // ---- Reports & NABH Quality Indicators ----

    @Transactional(readOnly = true)
    public OtReportResponse getReports(LocalDate fromDate, LocalDate toDate, Long roomId, String patientSource) {
        LocalDate from = fromDate != null ? fromDate : LocalDate.now().minusDays(30);
        LocalDate to = toDate != null ? toDate : LocalDate.now();
        String source = SecurityUtils.resolveReportSource(patientSource != null ? patientSource : "ALL");
        List<OtSurgeryCase> cases = caseRepository.searchCases(null, from, to, roomId, null, null, source);
        List<Long> caseIds = cases.stream().map(OtSurgeryCase::getId).toList();

        Map<Long, OtSafetyChecklist> whoMap = caseIds.isEmpty() ? Map.of() :
            whoRepository.findBySurgeryCaseIdIn(caseIds).stream()
                .collect(Collectors.toMap(w -> w.getSurgeryCase().getId(), w -> w));
        Map<Long, OtAnesthesiaRecord> anesthMap = caseIds.isEmpty() ? Map.of() :
            anesthesiaRepository.findBySurgeryCaseIdIn(caseIds).stream()
                .collect(Collectors.toMap(a -> a.getSurgeryCase().getId(), a -> a));

        long total = cases.size();
        long completed = cases.stream().filter(c -> "SURGERY_COMPLETED".equals(c.getStatus()) || "RECOVERY_PACU".equals(c.getStatus()) || "TRANSFERRED_TO_WARD".equals(c.getStatus())).count();
        long emergency = cases.stream().filter(c -> "EMERGENCY".equals(c.getPriority())).count();
        long elective = cases.stream().filter(c -> "ELECTIVE".equals(c.getPriority())).count();
        long cancelled = cases.stream().filter(c -> "CANCELLED".equals(c.getStatus())).count();
        long postponed = cases.stream().filter(c -> "POSTPONED".equals(c.getStatus())).count();

        double cancelRate = total == 0 ? 0.0 : round1(((cancelled + postponed) * 100.0) / total);
        long whoCompliant = cases.stream().filter(c -> {
            OtSafetyChecklist w = whoMap.get(c.getId());
            return w != null && w.isSignInCompleted() && w.isTimeOutCompleted() && w.isSignOutCompleted();
        }).count();
        double whoPct = completed == 0 ? 0.0 : round1((whoCompliant * 100.0) / completed);

        long abxCompliant = cases.stream().filter(c -> {
            OtSafetyChecklist w = whoMap.get(c.getId());
            return w != null && w.isTimeOutAntibioticWithin60Min();
        }).count();
        double abxPct = completed == 0 ? 0.0 : round1((abxCompliant * 100.0) / completed);

        List<Long> durations = new ArrayList<>();
        for (OtSurgeryCase c : cases) {
            OtAnesthesiaRecord a = anesthMap.get(c.getId());
            if (a != null && a.getWheelInAt() != null && a.getWheelOutAt() != null && !a.getWheelOutAt().isBefore(a.getWheelInAt())) {
                durations.add(Duration.between(a.getWheelInAt(), a.getWheelOutAt()).toMinutes());
            }
        }
        double avgDuration = durations.isEmpty() ? 0.0 : round1(durations.stream().mapToLong(Long::longValue).average().orElse(0.0));
        double avgTurnover = cases.stream()
            .map(OtSurgeryCase::getOtRoom)
            .filter(Objects::nonNull)
            .mapToInt(r -> r.getTurnoverMinutes() != null ? r.getTurnoverMinutes() : 30)
            .average().orElse(30.0);

        BigDecimal totalBilled = cases.stream()
            .map(c -> c.getBilledAmount() != null ? c.getBilledAmount() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ImplantRegisterItem> implants = consumableRepository.findAllImplants().stream()
            .filter(i -> {
                LocalDate sd = i.getSurgeryCase().getScheduledDate();
                return sd == null || (!sd.isBefore(from) && !sd.isAfter(to));
            })
            .map(i -> {
                OtSurgeryCase sc = i.getSurgeryCase();
                Patient p = sc.getPatient();
                String pName = p != null ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim() : "-";
                return new ImplantRegisterItem(
                    sc.getOtCaseNo(),
                    sc.getScheduledDate(),
                    sc.getPmrn(),
                    pName,
                    sc.getIpid(),
                    sc.getProcedureName(),
                    sc.getPrimarySurgeon(),
                    i.getItemName(),
                    i.getManufacturer(),
                    i.getLotSerialNo(),
                    i.getUdiCode(),
                    i.getQuantity(),
                    i.getTotalAmount()
                );
            })
            .toList();

        return new OtReportResponse(
            from, to, total, completed, emergency, elective, cancelled, postponed,
            cancelRate, whoPct, abxPct, avgDuration, round1(avgTurnover), totalBilled,
            toSummaryList(cases), implants
        );
    }

    // ---- Helpers ----

    private void assertNoScheduleConflict(
        OtRoom room,
        Long excludeCaseId,
        LocalDateTime start,
        LocalDateTime end,
        String surgeon
    ) {
        int turnover = room.getTurnoverMinutes() != null ? room.getTurnoverMinutes() : 30;
        LocalDateTime windowStart = start.minusMinutes(turnover);
        LocalDateTime windowEnd = end.plusMinutes(turnover);
        List<OtSurgeryCase> roomConflicts = caseRepository.findOverlappingRoomCases(room.getId(), excludeCaseId, windowStart, windowEnd);
        if (!roomConflicts.isEmpty()) {
            OtSurgeryCase conflict = roomConflicts.get(0);
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "OT room " + room.getRoomCode() + " is already booked (" + conflict.getOtCaseNo()
                    + " " + conflict.getScheduledStart().toLocalTime() + "-" + conflict.getScheduledEnd().toLocalTime()
                    + " including " + turnover + " min turnover)"
            );
        }
        List<OtSurgeryCase> surgeonConflicts = caseRepository.findOverlappingSurgeonCases(surgeon, excludeCaseId, start, end);
        if (!surgeonConflicts.isEmpty()) {
            OtSurgeryCase conflict = surgeonConflicts.get(0);
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Surgeon " + surgeon + " has an overlapping OT booking (" + conflict.getOtCaseNo() + ")"
            );
        }
    }

    private BigDecimal resolveProcedureRateForIp(OtProcedureMaster proc, ServiceMaster svc, IpAdmission adm) {
        String ward = adm.getWardName() != null ? adm.getWardName().toUpperCase(Locale.ROOT) : "";
        String bedType = adm.getBedType() != null ? adm.getBedType().toUpperCase(Locale.ROOT) : "";
        boolean isIcu = ward.contains("ICU") || bedType.contains("ICU");
        boolean isSpecial = ward.contains("PRIVATE") || ward.contains("DELUXE") || bedType.contains("PRIVATE");
        if (proc != null) {
            if (isIcu) return proc.getIpIcuRate();
            if (isSpecial) return proc.getIpSpecialRate();
            return proc.getIpGeneralRate();
        }
        if (svc != null) {
            if (isIcu) return svc.getIpIcuRate();
            if (isSpecial) return svc.getIpSpecialRate();
            return svc.getIpGeneralRate();
        }
        return new BigDecimal("15000.00");
    }

    private BigDecimal computeOtRoomFee(OtSurgeryCase sc) {
        BigDecimal hourly = sc.getOtRoom() != null && sc.getOtRoom().getHourlyRate() != null
            ? sc.getOtRoom().getHourlyRate()
            : new BigDecimal("2500.00");
        long minutes = sc.getEstimatedDurationMinutes() != null ? sc.getEstimatedDurationMinutes() : 60;
        OtAnesthesiaRecord a = anesthesiaRepository.findBySurgeryCaseId(sc.getId()).orElse(null);
        if (a != null && a.getWheelInAt() != null && a.getWheelOutAt() != null && a.getWheelOutAt().isAfter(a.getWheelInAt())) {
            minutes = Math.max(30L, Duration.between(a.getWheelInAt(), a.getWheelOutAt()).toMinutes());
        }
        BigDecimal hours = BigDecimal.valueOf(Math.max(1L, (minutes + 29L) / 30L) * 0.5);
        return hourly.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }

    private OtAnesthesiaRecord getOrInitAnesthesia(OtSurgeryCase sc) {
        return anesthesiaRepository.findBySurgeryCaseId(sc.getId()).orElseGet(() -> {
            OtAnesthesiaRecord a = new OtAnesthesiaRecord();
            a.setSurgeryCase(sc);
            a.setAnesthesiaType(sc.getProcedure() != null ? sc.getProcedure().getDefaultAnesthesiaType() : "GA");
            a.setAnesthetistName(sc.getAnesthetist());
            return a;
        });
    }

    private OtOperativeNote getOrInitOperativeNote(OtSurgeryCase sc) {
        return operativeNoteRepository.findBySurgeryCaseId(sc.getId()).orElseGet(() -> {
            OtOperativeNote n = new OtOperativeNote();
            n.setSurgeryCase(sc);
            n.setPreOpDiagnosis(sc.getPreOpDiagnosis());
            n.setProcedurePerformed(sc.getProcedureName());
            n.setSurgeonName(sc.getPrimarySurgeon());
            n.setAssistantName(sc.getAssistantSurgeon());
            n.setScrubNurseName(sc.getScrubNurse());
            n.setCirculatingNurseName(sc.getCirculatingNurse());
            return n;
        });
    }

    private OtReadinessSnapshot buildReadinessSnapshot(OtSurgeryCase sc) {
        String allergies = sc.getIpAdmission() != null ? sc.getIpAdmission().getDrugAllergies() : null;
        boolean npoActive = false;
        int labTotal = 0;
        int labVerified = 0;
        int radTotal = 0;
        int radVerified = 0;
        int bbTotal = 0;
        int bbReady = 0;
        BigDecimal advancePaid = BigDecimal.ZERO;

        if (sc.getIpAdmission() != null && dietOrderRepository != null) {
            npoActive = dietOrderRepository.findByIpAdmissionIdAndStatusIgnoreCase(sc.getIpAdmission().getId(), "ACTIVE")
                .stream().anyMatch(IpDietOrder::isNpo);
        }
        if (labOrderRepository != null) {
            List<LabOrder> labs = sc.getIpid() != null
                ? labOrderRepository.findByIpidWithDetails(sc.getIpid())
                : (sc.getOpid() != null ? labOrderRepository.findByOpidWithDetails(sc.getOpid()) : List.of());
            labTotal = (int) labs.stream().filter(l -> !"CANCELLED".equalsIgnoreCase(l.getStatus())).count();
            labVerified = (int) labs.stream().filter(l -> "VERIFIED".equalsIgnoreCase(l.getStatus())).count();
        }
        if (radiologyOrderRepository != null) {
            List<RadiologyOrder> rads = sc.getIpid() != null
                ? radiologyOrderRepository.findByIpidWithDetails(sc.getIpid())
                : (sc.getOpid() != null ? radiologyOrderRepository.findByOpidWithDetails(sc.getOpid()) : List.of());
            radTotal = (int) rads.stream().filter(r -> !"CANCELLED".equalsIgnoreCase(r.getStatus())).count();
            radVerified = (int) rads.stream().filter(r -> "VERIFIED".equalsIgnoreCase(r.getStatus()) || "REPORTED".equalsIgnoreCase(r.getStatus())).count();
        }
        if (sc.getIpid() != null && bloodRequestRepository != null) {
            List<BbBloodRequest> reqs = bloodRequestRepository.findByIpidOrderByRequestDateTimeAsc(sc.getIpid());
            bbTotal = reqs.size();
            bbReady = (int) reqs.stream().filter(r -> "CROSSMATCHED".equalsIgnoreCase(r.getStatus()) || "ISSUED".equalsIgnoreCase(r.getStatus())).count();
        }
        if (sc.getIpAdmission() != null && ipAdvanceRepository != null) {
            advancePaid = ipAdvanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(sc.getIpAdmission().getId())
                .stream()
                .map(a -> "REFUND".equalsIgnoreCase(a.getEntryType()) ? a.getAmount().negate() : a.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        return new OtReadinessSnapshot(
            allergies, npoActive, labTotal, labVerified, radTotal, radVerified, bbTotal, bbReady, advancePaid
        );
    }

    private List<OtSurgeryCaseSummary> toSummaryList(List<OtSurgeryCase> cases) {
        if (cases.isEmpty()) return List.of();
        List<Long> ids = cases.stream().map(OtSurgeryCase::getId).toList();
        Map<Long, OtPacAssessment> pacMap = pacRepository.findBySurgeryCaseIdIn(ids).stream()
            .collect(Collectors.toMap(p -> p.getSurgeryCase().getId(), p -> p));
        Map<Long, OtPreopClearance> preMap = preopRepository.findBySurgeryCaseIdIn(ids).stream()
            .collect(Collectors.toMap(p -> p.getSurgeryCase().getId(), p -> p));
        Map<Long, OtSafetyChecklist> whoMap = whoRepository.findBySurgeryCaseIdIn(ids).stream()
            .collect(Collectors.toMap(w -> w.getSurgeryCase().getId(), w -> w));
        Map<Long, OtOperativeNote> noteMap = operativeNoteRepository.findBySurgeryCaseIdIn(ids).stream()
            .collect(Collectors.toMap(n -> n.getSurgeryCase().getId(), n -> n));

        return cases.stream()
            .map(c -> OtSurgeryCaseSummary.from(
                c, pacMap.get(c.getId()), preMap.get(c.getId()), whoMap.get(c.getId()), noteMap.get(c.getId())
            ))
            .toList();
    }

    private OtSurgeryCaseDetail buildCaseDetail(OtSurgeryCase sc) {
        Long id = sc.getId();
        OtPacAssessment pac = pacRepository.findBySurgeryCaseId(id).orElse(null);
        OtPreopClearance preop = preopRepository.findBySurgeryCaseId(id).orElse(null);
        OtSafetyChecklist who = whoRepository.findBySurgeryCaseId(id).orElse(null);
        OtAnesthesiaRecord anesth = anesthesiaRepository.findBySurgeryCaseId(id).orElse(null);
        OtOperativeNote opNote = operativeNoteRepository.findBySurgeryCaseId(id).orElse(null);
        List<OtConsumableResponse> consumables = consumableRepository.findBySurgeryCaseIdDetailed(id).stream()
            .map(OtConsumableResponse::from)
            .toList();

        return new OtSurgeryCaseDetail(
            OtSurgeryCaseSummary.from(sc, pac, preop, who, opNote),
            sc.getRequiredEquipment(),
            sc.getBloodRequirementNotes(),
            sc.getPreOpDiagnosis(),
            sc.getNpoInstruction(),
            sc.getRemarks(),
            sc.getCancellationReason(),
            sc.getCancelledBy(),
            sc.getCancelledAt(),
            sc.isPostToBilling(),
            buildReadinessSnapshot(sc),
            OtPacResponse.from(pac),
            OtPreopClearanceResponse.from(preop),
            OtWhoChecklistResponse.from(who),
            OtAnesthesiaResponse.from(anesth),
            OtOperativeNoteResponse.from(opNote),
            consumables
        );
    }

    private String nextOtCaseNo(LocalDate date) {
        String prefix = "OT-" + date.format(DATE_FMT);
        long seq = idSequenceService.nextSequence(
            "OT_CASE_" + date.format(DATE_FMT),
            () -> extractSuffix(caseRepository.findMaxCaseNoByPrefix(prefix), prefix)
        );
        String candidate = prefix + String.format("%04d", seq);
        while (caseRepository.existsByOtCaseNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private long extractSuffix(Optional<String> maxCode, String prefix) {
        if (maxCode.isEmpty()) return 0L;
        String code = maxCode.get();
        if (!code.startsWith(prefix)) return 0L;
        try {
            return Long.parseLong(code.substring(prefix.length()));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
