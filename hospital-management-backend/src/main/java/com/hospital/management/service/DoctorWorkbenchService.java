package com.hospital.management.service;

import com.hospital.management.dto.BloodBankDtos;
import com.hospital.management.dto.DoctorDashboardResponse;
import com.hospital.management.dto.DoctorDashboardResponse.CriticalAlertItem;
import com.hospital.management.dto.DoctorDashboardResponse.IpCensusSummary;
import com.hospital.management.dto.DoctorDashboardResponse.OpQueueSummary;
import com.hospital.management.dto.DoctorDashboardResponse.PendingDischargeItem;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpDietMealLogResponse;
import com.hospital.management.dto.IpDietOrderRequest;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpPatientSnapshotResponse;
import com.hospital.management.dto.IpPatientSnapshotResponse.FluidBalanceSummary;
import com.hospital.management.dto.IpRoundRequest;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.IpServiceOrderRequest;
import com.hospital.management.dto.IpServiceOrderResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.Phase4Dtos.*;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.dto.RoundWithOrdersRequest;
import com.hospital.management.dto.RoundWithOrdersResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpSpecialistReferral;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.OpClinicalConsultation;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietMealLogRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.IpSpecialistReferralRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.repository.OpClinicalConsultationRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorWorkbenchService {

    private final IpClinicalService ipClinicalService;
    private final NursingStationService nursingStationService;

    private IpAdmissionRepository admissionRepository;
    private OpConsultationRepository opConsultationRepository;
    private OpClinicalConsultationRepository opClinicalConsultationRepository;
    private IpDailyRoundNoteRepository roundRepository;
    private IpDietOrderRepository dietOrderRepository;
    private IpDietMealLogRepository mealLogRepository;
    private IpServiceOrderRepository serviceOrderRepository;
    private NursingCarePlanRepository carePlanRepository;
    private NursingCareTaskRepository careTaskRepository;
    private MedicationOrderRepository medicationOrderRepository;
    private MedicationAdministrationRepository marRepository;
    private NursingVitalsRecordRepository vitalsRepository;
    private IpDischargeSummaryRepository dischargeSummaryRepository;
    private IpDischargeSummaryService dischargeSummaryService;
    private LabOrderRepository labOrderRepository;
    private LabOrderService labOrderService;
    private RadiologyOrderRepository radiologyOrderRepository;
    private RadiologyOrderService radiologyOrderService;
    private BbBloodRequestRepository bloodRequestRepository;
    private PatientRepository patientRepository;
    private IpSpecialistReferralRepository referralRepository;

    public DoctorWorkbenchService(
        IpClinicalService ipClinicalService,
        NursingStationService nursingStationService
    ) {
        this.ipClinicalService = ipClinicalService;
        this.nursingStationService = nursingStationService;
    }

    @Autowired(required = false) public void setAdmissionRepository(IpAdmissionRepository r) { this.admissionRepository = r; }
    @Autowired(required = false) public void setOpConsultationRepository(OpConsultationRepository r) { this.opConsultationRepository = r; }
    @Autowired(required = false) public void setOpClinicalConsultationRepository(OpClinicalConsultationRepository r) { this.opClinicalConsultationRepository = r; }
    @Autowired(required = false) public void setRoundRepository(IpDailyRoundNoteRepository r) { this.roundRepository = r; }
    @Autowired(required = false) public void setDietOrderRepository(IpDietOrderRepository r) { this.dietOrderRepository = r; }
    @Autowired(required = false) public void setMealLogRepository(IpDietMealLogRepository r) { this.mealLogRepository = r; }
    @Autowired(required = false) public void setServiceOrderRepository(IpServiceOrderRepository r) { this.serviceOrderRepository = r; }
    @Autowired(required = false) public void setCarePlanRepository(NursingCarePlanRepository r) { this.carePlanRepository = r; }
    @Autowired(required = false) public void setCareTaskRepository(NursingCareTaskRepository r) { this.careTaskRepository = r; }
    @Autowired(required = false) public void setMedicationOrderRepository(MedicationOrderRepository r) { this.medicationOrderRepository = r; }
    @Autowired(required = false) public void setMarRepository(MedicationAdministrationRepository r) { this.marRepository = r; }
    @Autowired(required = false) public void setVitalsRepository(NursingVitalsRecordRepository r) { this.vitalsRepository = r; }
    @Autowired(required = false) public void setDischargeSummaryRepository(IpDischargeSummaryRepository r) { this.dischargeSummaryRepository = r; }
    @Autowired(required = false) public void setDischargeSummaryService(IpDischargeSummaryService s) { this.dischargeSummaryService = s; }
    @Autowired(required = false) public void setLabOrderRepository(LabOrderRepository r) { this.labOrderRepository = r; }
    @Autowired(required = false) public void setLabOrderService(LabOrderService s) { this.labOrderService = s; }
    @Autowired(required = false) public void setRadiologyOrderRepository(RadiologyOrderRepository r) { this.radiologyOrderRepository = r; }
    @Autowired(required = false) public void setRadiologyOrderService(RadiologyOrderService s) { this.radiologyOrderService = s; }
    @Autowired(required = false) public void setBloodRequestRepository(BbBloodRequestRepository r) { this.bloodRequestRepository = r; }
    @Autowired(required = false) public void setPatientRepository(PatientRepository r) { this.patientRepository = r; }
    @Autowired(required = false) public void setReferralRepository(IpSpecialistReferralRepository r) { this.referralRepository = r; }

    @Transactional
    public RoundWithOrdersResponse saveRoundWithOrders(String ipid, RoundWithOrdersRequest req) {
        if (req == null || req.planAndAdvice() == null || req.planAndAdvice().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan & advice is required");
        }

        String medsText = req.medications();
        if ((medsText == null || medsText.isBlank()) && req.medicationOrders() != null && !req.medicationOrders().isEmpty()) {
            medsText = req.medicationOrders().stream()
                .filter(m -> m != null && m.drugName() != null && !m.drugName().isBlank())
                .map(m -> String.join(" ",
                    m.drugName().trim(),
                    m.dose() != null ? m.dose().trim() : "",
                    m.route() != null ? m.route().trim() : "ORAL",
                    m.frequency() != null ? m.frequency().trim() : "BD"
                ).trim())
                .collect(Collectors.joining("; "));
        }

        IpRoundResponse round = ipClinicalService.createRound(new IpRoundRequest(
            ipid,
            req.roundDateTime(),
            req.roundType(),
            req.doctorName(),
            req.severityFlag(),
            req.subjectiveFindings(),
            req.objectiveFindings(),
            req.assessment(),
            req.planAndAdvice(),
            medsText
        ));

        List<MedicationOrderResponse> createdMeds = new ArrayList<>();
        if (req.medicationOrders() != null) {
            for (RoundWithOrdersRequest.MedOrderInput m : req.medicationOrders()) {
                if (m == null || m.drugName() == null || m.drugName().isBlank()) continue;
                String dose = (m.dose() == null || m.dose().isBlank()) ? "As directed" : m.dose().trim();
                createdMeds.add(nursingStationService.createMedicationOrder(new MedicationOrderRequest(
                    round.ipid(),
                    m.drugName().trim(),
                    dose,
                    m.route(),
                    m.frequency(),
                    m.scheduleTimes(),
                    round.doctorName(),
                    m.startDate(),
                    m.endDate(),
                    m.instructions()
                )));
            }
        }

        IpDietOrderResponse createdDiet = null;
        if (req.dietOrder() != null && req.dietOrder().dietType() != null && !req.dietOrder().dietType().isBlank()) {
            createdDiet = ipClinicalService.createDietOrder(new IpDietOrderRequest(
                round.ipid(),
                req.dietOrder().dietType(),
                req.dietOrder().npo(),
                req.dietOrder().allergiesAndRestrictions(),
                req.dietOrder().caloriesTarget(),
                round.doctorName(),
                null,
                req.dietOrder().instructions()
            ));
        }

        List<NursingTaskResponse> createdTasks = new ArrayList<>();
        if (req.nursingTasks() != null) {
            for (RoundWithOrdersRequest.TaskInput t : req.nursingTasks()) {
                if (t == null || t.title() == null || t.title().isBlank()) continue;
                createdTasks.add(nursingStationService.createTask(new NursingTaskRequest(
                    round.ipid(),
                    null,
                    t.taskCategory() != null ? t.taskCategory() : "DOCTOR_ORDER",
                    t.title().trim(),
                    t.instructions(),
                    t.priority(),
                    t.frequency(),
                    t.dueAt(),
                    null,
                    round.id(),
                    round.doctorName()
                )));
            }
        }

        List<IpServiceOrderResponse> createdServices = new ArrayList<>();
        if (req.serviceOrders() != null) {
            for (RoundWithOrdersRequest.ServiceOrderInput s : req.serviceOrders()) {
                if (s == null || (s.serviceId() == null && (s.serviceName() == null || s.serviceName().isBlank()))) {
                    continue;
                }
                createdServices.add(ipClinicalService.createServiceOrder(new IpServiceOrderRequest(
                    round.ipid(),
                    s.serviceId(),
                    s.serviceName(),
                    s.categoryName(),
                    s.quantity(),
                    null,
                    s.priority(),
                    round.doctorName(),
                    null,
                    s.postToBilling(),
                    s.notes()
                )));
            }
        }

        return new RoundWithOrdersResponse(round, createdMeds, createdDiet, createdTasks, createdServices);
    }

    @Transactional(readOnly = true)
    public DoctorDashboardResponse getDoctorDashboard(String doctorFilter, String specializationFilter, LocalDate opDate) {
        LocalDate targetDate = opDate != null ? opDate : LocalDate.now();
        String doc = trimToNull(doctorFilter);
        String spec = trimToNull(specializationFilter);

        List<OpConsultation> opList = opConsultationRepository != null
            ? opConsultationRepository.findByRegistrationDateWithPatient(targetDate, doc, spec)
            : List.of();

        Map<String, OpClinicalConsultation> clinicalByOpid = new HashMap<>();
        if (opClinicalConsultationRepository != null && !opList.isEmpty()) {
            List<String> opids = opList.stream().map(c -> c.getOpid().toUpperCase()).toList();
            for (OpClinicalConsultation oc : opClinicalConsultationRepository.findByOpidIn(opids)) {
                clinicalByOpid.put(oc.getOpid().toUpperCase(), oc);
            }
        }

        List<OpQueueSummary> opQueue = new ArrayList<>();
        for (OpConsultation c : opList) {
            Patient p = c.getPatient();
            String pName = p != null
                ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim()
                : "";
            OpClinicalConsultation oc = clinicalByOpid.get(c.getOpid().toUpperCase());
            opQueue.add(new OpQueueSummary(
                c.getId(),
                c.getOpid(),
                p != null ? p.getPmrn() : null,
                pName,
                p != null ? p.getAge() : null,
                p != null ? p.getAgeUnit() : null,
                p != null ? p.getGender() : null,
                p != null ? p.getMobileNumber() : null,
                c.getDoctor(),
                c.getSpecialization(),
                c.getUnitName(),
                c.getRegistrationDate(),
                c.getCreatedAt(),
                oc != null ? oc.getConsultationStatus() : "WAITING",
                oc != null ? oc.getProvisionalDiagnosis() : null,
                oc != null && oc.isAdmissionAdvised()
            ));
        }

        List<IpAdmission> admitted = admissionRepository != null
            ? admissionRepository.search("", "ADMITTED").stream()
                .filter(a -> doc == null || (a.getDoctor() != null && a.getDoctor().toLowerCase().contains(doc.toLowerCase())))
                .filter(a -> spec == null || (a.getSpecialization() != null && a.getSpecialization().equalsIgnoreCase(spec)))
                .toList()
            : List.of();

        Map<String, IpDietOrder> dietByIpid = new HashMap<>();
        if (dietOrderRepository != null) {
            for (IpDietOrder d : dietOrderRepository.search(null, null, "ACTIVE")) {
                dietByIpid.putIfAbsent(d.getIpid(), d);
            }
        }

        Map<String, NursingVitalsRecord> latestVitalsByIpid = new HashMap<>();
        if (vitalsRepository != null) {
            for (NursingVitalsRecord v : vitalsRepository.search(null, null, "ALL")) {
                latestVitalsByIpid.putIfAbsent(v.getIpid(), v);
            }
        }

        Map<String, IpDailyRoundNote> latestRoundByIpid = new HashMap<>();
        if (roundRepository != null) {
            for (IpDailyRoundNote r : roundRepository.search(null, null)) {
                latestRoundByIpid.putIfAbsent(r.getIpid(), r);
            }
        }

        Map<String, IpDischargeSummary> dsByIpid = new HashMap<>();
        if (dischargeSummaryRepository != null) {
            for (IpDischargeSummary ds : dischargeSummaryRepository.search("", "ALL")) {
                dsByIpid.putIfAbsent(ds.getIpid(), ds);
            }
        }

        List<IpCensusSummary> ipSummaries = new ArrayList<>();
        List<CriticalAlertItem> alerts = new ArrayList<>();
        List<PendingDischargeItem> pendingDischarges = new ArrayList<>();

        for (IpAdmission a : admitted) {
            Patient p = a.getPatient();
            String pName = p != null
                ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim()
                : "";
            IpDietOrder diet = dietByIpid.get(a.getIpid());
            NursingVitalsRecord lv = latestVitalsByIpid.get(a.getIpid());
            IpDailyRoundNote lr = latestRoundByIpid.get(a.getIpid());
            IpDischargeSummary ds = dsByIpid.get(a.getIpid());
            String dsStatus = ds != null ? ds.getStatus() : "NOT_STARTED";

            String vitalsSummary = formatVitalsSummary(lv);
            String alertFlag = lv != null ? lv.getAlertFlag() : "NONE";

            if ("CRITICAL".equalsIgnoreCase(alertFlag)) {
                alerts.add(new CriticalAlertItem(
                    "VITALS",
                    a.getIpid(),
                    pName,
                    a.getWardName(),
                    a.getBedNumber(),
                    vitalsSummary,
                    "CRITICAL",
                    lv.getRecordedAt()
                ));
            }
            if (lr != null && "CRITICAL".equalsIgnoreCase(lr.getSeverityFlag())) {
                alerts.add(new CriticalAlertItem(
                    "ROUND",
                    a.getIpid(),
                    pName,
                    a.getWardName(),
                    a.getBedNumber(),
                    lr.getRoundCode() + ": " + (lr.getAssessment() != null ? lr.getAssessment() : lr.getPlanAndAdvice()),
                    "CRITICAL",
                    lr.getRoundDateTime()
                ));
            }

            if (!"FINALIZED".equalsIgnoreCase(dsStatus)) {
                pendingDischarges.add(new PendingDischargeItem(
                    a.getIpid(),
                    pName,
                    a.getWardName(),
                    a.getBedNumber(),
                    a.getDoctor(),
                    dsStatus,
                    ds != null && ds.isNursingCleared(),
                    ds != null && ds.isBillingCleared(),
                    ds != null && ds.isPharmacyCleared()
                ));
            }

            ipSummaries.add(new IpCensusSummary(
                a.getId(),
                a.getIpid(),
                a.getPmrn(),
                pName,
                p != null ? p.getAge() : null,
                p != null ? p.getGender() : null,
                a.getWardName(),
                a.getBedNumber(),
                a.getBedType(),
                a.getDoctor(),
                a.getSpecialization(),
                a.getAdmitDateTime(),
                a.getProvisionalDiagnosis(),
                diet != null ? diet.getDietType() : null,
                diet != null && diet.isNpo(),
                vitalsSummary,
                alertFlag,
                lr != null ? lr.getRoundCode() : null,
                lr != null ? lr.getSeverityFlag() : null,
                lr == null || lr.isNurseAcknowledged(),
                dsStatus,
                a.getDrugAllergies() != null ? a.getDrugAllergies() : (p != null ? p.getDrugAllergies() : null),
                a.getFallRiskLevel(),
                a.getIsolationPrecautions()
            ));
        }

        return new DoctorDashboardResponse(
            opQueue.size(),
            ipSummaries.size(),
            alerts.size(),
            pendingDischarges.size(),
            opQueue,
            ipSummaries,
            alerts,
            pendingDischarges
        );
    }

    @Transactional
    public IpPatientSnapshotResponse getPatientSnapshot(String ipid) {
        if (admissionRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Admission repository unavailable");
        }
        String cleanIpid = ipid == null ? "" : ipid.trim();
        IpAdmission admission = admissionRepository.findByIpidWithPatient(cleanIpid)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
        String resolvedIpid = admission.getIpid();

        IpAdmissionResponse admDto = IpAdmissionResponse.from(admission);
        List<IpRoundResponse> rounds = roundRepository != null
            ? roundRepository.search(resolvedIpid, null).stream().map(IpRoundResponse::from).toList()
            : List.of();
        List<IpDietOrderResponse> dietHistory = dietOrderRepository != null
            ? dietOrderRepository.search(resolvedIpid, null, "ALL").stream().map(IpDietOrderResponse::from).toList()
            : List.of();
        IpDietOrderResponse activeDiet = dietHistory.stream()
            .filter(d -> "ACTIVE".equalsIgnoreCase(d.status()))
            .findFirst()
            .orElse(null);

        List<IpDietMealLogResponse> todayMeals = mealLogRepository != null
            ? mealLogRepository.findByIpidAndMealDate(resolvedIpid, LocalDate.now()).stream()
                .map(IpDietMealLogResponse::from)
                .toList()
            : List.of();

        List<MedicationOrderResponse> medOrders = medicationOrderRepository != null
            ? medicationOrderRepository.search(resolvedIpid, null, "ALL").stream()
                .map(MedicationOrderResponse::from)
                .toList()
            : List.of();

        List<MedicationOrderResponse.MarLogItem> todayMar = nursingStationService.getOrGenerateMarSchedule(LocalDate.now(), resolvedIpid, null);

        List<NursingCarePlanResponse> carePlans = carePlanRepository != null
            ? carePlanRepository.search(resolvedIpid, null, "ALL").stream().map(NursingCarePlanResponse::from).toList()
            : List.of();

        List<NursingTaskResponse> tasks = careTaskRepository != null
            ? careTaskRepository.search(resolvedIpid, null, "ALL").stream().map(NursingTaskResponse::from).toList()
            : List.of();

        List<IpServiceOrderResponse> serviceOrders = serviceOrderRepository != null
            ? serviceOrderRepository.search(resolvedIpid, null, "ALL").stream().map(IpServiceOrderResponse::from).toList()
            : List.of();

        List<NursingVitalsResponse> vitals = vitalsRepository != null
            ? vitalsRepository.search(resolvedIpid, null, "ALL").stream().map(NursingVitalsResponse::from).toList()
            : List.of();

        LocalDateTime cutoff24h = LocalDateTime.now().minusHours(24);
        int totalIntake = 0;
        int totalOutput = 0;
        int ioEntries = 0;
        for (NursingVitalsResponse v : vitals) {
            if (v.recordedAt() != null && !v.recordedAt().isBefore(cutoff24h)) {
                if (v.intakeMl() != null || v.outputMl() != null) {
                    ioEntries++;
                    totalIntake += v.intakeMl() != null ? v.intakeMl() : 0;
                    totalOutput += v.outputMl() != null ? v.outputMl() : 0;
                }
            }
        }
        FluidBalanceSummary fluidBalance = new FluidBalanceSummary(totalIntake, totalOutput, totalIntake - totalOutput, ioEntries);

        List<LabOrderResponse> labOrders = (labOrderRepository != null && labOrderService != null)
            ? labOrderRepository.findByIpidWithDetails(resolvedIpid).stream()
                .map(LabOrder::getId)
                .map(labOrderService::getOrder)
                .toList()
            : List.of();

        List<RadiologyDtos.OrderResponse> radOrders = (radiologyOrderRepository != null && radiologyOrderService != null)
            ? radiologyOrderRepository.findByIpidWithDetails(resolvedIpid).stream()
                .map(RadiologyOrder::getId)
                .map(radiologyOrderService::getOrder)
                .toList()
            : List.of();

        List<BloodBankDtos.BloodRequestResponse> bloodRequests = bloodRequestRepository != null
            ? bloodRequestRepository.findByIpidOrderByRequestDateTimeAsc(resolvedIpid).stream()
                .map(BloodBankDtos.BloodRequestResponse::from)
                .toList()
            : List.of();

        IpDischargeSummaryResponse ds = dischargeSummaryService != null
            ? dischargeSummaryService.getByIpid(resolvedIpid)
            : null;

        return new IpPatientSnapshotResponse(
            admDto,
            rounds,
            activeDiet,
            dietHistory,
            todayMeals,
            medOrders,
            todayMar,
            carePlans,
            tasks,
            serviceOrders,
            vitals,
            fluidBalance,
            labOrders,
            radOrders,
            bloodRequests,
            ds
        );
    }

    @Transactional
    public IpAdmissionResponse updateSafetyProfile(String ipid, SafetyProfileRequest req) {
        if (admissionRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Admission repository unavailable");
        }
        IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));

        if (req != null) {
            if (req.drugAllergies() != null) {
                adm.setDrugAllergies(trimToNull(req.drugAllergies()));
                if (adm.getPatient() != null && patientRepository != null) {
                    adm.getPatient().setDrugAllergies(trimToNull(req.drugAllergies()));
                    patientRepository.save(adm.getPatient());
                }
            }
            if (req.foodAllergies() != null) {
                adm.setFoodAllergies(trimToNull(req.foodAllergies()));
                if (adm.getPatient() != null && patientRepository != null) {
                    adm.getPatient().setFoodAllergies(trimToNull(req.foodAllergies()));
                    patientRepository.save(adm.getPatient());
                }
            }
            if (req.fallRiskLevel() != null) {
                String fall = req.fallRiskLevel().trim().toUpperCase();
                if (!Set.of("LOW", "MODERATE", "HIGH").contains(fall)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid fallRiskLevel: " + req.fallRiskLevel());
                }
                adm.setFallRiskLevel(fall);
            }
            if (req.isolationPrecautions() != null) {
                String iso = req.isolationPrecautions().trim().toUpperCase();
                if (!Set.of("NONE", "CONTACT", "DROPLET", "AIRBORNE").contains(iso)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid isolationPrecautions: " + req.isolationPrecautions());
                }
                adm.setIsolationPrecautions(iso);
            }
            if (req.codeStatus() != null) {
                String code = req.codeStatus().trim().toUpperCase();
                if (!Set.of("FULL", "DNR").contains(code)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid codeStatus: " + req.codeStatus());
                }
                adm.setCodeStatus(code);
            }
        }
        return IpAdmissionResponse.from(admissionRepository.save(adm));
    }

    @Transactional(readOnly = true)
    public List<SpecialistReferralResponse> listReferrals(String ipid) {
        if (referralRepository == null) return List.of();
        return referralRepository.findByIpidWithAdmission(trimToNull(ipid)).stream()
            .map(SpecialistReferralResponse::from)
            .toList();
    }

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    @Transactional
    public SpecialistReferralResponse createReferral(String ipid, SpecialistReferralRequest req) {
        if (admissionRepository == null || referralRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Referral service unavailable");
        }
        if (req == null || trimToNull(req.targetSpecialty()) == null || trimToNull(req.reason()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target specialty and reason are required");
        }
        IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));

        String prefix = "REF-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String code;
        if (sequenceService != null) {
            code = sequenceService.nextDailyCode(
                prefix,
                () -> referralRepository.findMaxCodeByPrefix(prefix),
                referralRepository::existsByReferralCode,
                4
            );
        } else {
            long serial = 1L;
            var maxOpt = referralRepository.findMaxCodeByPrefix(prefix);
            if (maxOpt.isPresent() && maxOpt.get().startsWith(prefix)) {
                try { serial = Long.parseLong(maxOpt.get().substring(prefix.length())) + 1; } catch (NumberFormatException ignored) {}
            }
            code = prefix + String.format("%04d", serial);
            while (referralRepository.existsByReferralCode(code)) {
                serial++;
                code = prefix + String.format("%04d", serial);
            }
        }

        IpSpecialistReferral ref = new IpSpecialistReferral();
        ref.setReferralCode(code);
        ref.setIpAdmission(adm);
        ref.setIpid(adm.getIpid());
        ref.setRequestingDoctor(trimToNull(req.requestingDoctor()) != null ? req.requestingDoctor().trim() : adm.getDoctor());
        ref.setTargetSpecialty(req.targetSpecialty().trim());
        ref.setTargetDoctor(trimToNull(req.targetDoctor()));
        ref.setUrgency(trimToNull(req.urgency()) != null ? req.urgency().trim().toUpperCase() : "ROUTINE");
        ref.setReason(req.reason().trim());
        ref.setStatus("REQUESTED");
        return SpecialistReferralResponse.from(referralRepository.save(ref));
    }

    @Transactional
    public SpecialistReferralResponse replyReferral(Long id, SpecialistReferralReplyRequest req) {
        if (referralRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Referral service unavailable");
        }
        IpSpecialistReferral ref = referralRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Referral not found"));
        String st = req != null && trimToNull(req.status()) != null ? req.status().trim().toUpperCase() : "COMPLETED";
        if (!Set.of("REQUESTED", "ACCEPTED", "COMPLETED").contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid referral status: " + st);
        }
        ref.setStatus(st);
        if (req != null && trimToNull(req.consultantReply()) != null) {
            ref.setConsultantReply(req.consultantReply().trim());
        }
        ref.setRepliedBy(SecurityUtils.currentUsernameOrSystem());
        ref.setRepliedAt(LocalDateTime.now());
        return SpecialistReferralResponse.from(referralRepository.save(ref));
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
        return parts.isEmpty() ? "Recorded" : String.join(" | ", parts);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
