package com.hospital.management.service;

import com.hospital.management.dto.BloodBankDtos;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse.BloodBankDossier;
import com.hospital.management.dto.IpCaseSheetDossierResponse.DoctorDayGroup;
import com.hospital.management.dto.IpCaseSheetDossierResponse.InvestigationOrderItem;
import com.hospital.management.dto.IpCaseSheetDossierResponse.NursingDayGroup;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.IpServiceOrderResponse;
import com.hospital.management.dto.IpTransferResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.Phase4Dtos;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.OtSurgeryCase;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.repository.BbBloodIssueRepository;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.BbCrossmatchRepository;
import com.hospital.management.repository.BbTransfusionMonitorRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpBedTransferRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.IpSpecialistReferralRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingLineTrackerRepository;
import com.hospital.management.repository.NursingProgressNoteRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.repository.OtSurgeryCaseRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class IpCaseSheetDossierService {

    private final IpAdmissionRepository admissionRepository;
    private final IpBedTransferRepository transferRepository;
    private final IpDailyRoundNoteRepository roundRepository;
    private final NursingCarePlanRepository carePlanRepository;
    private final NursingVitalsRecordRepository vitalsRepository;
    private final NursingCareTaskRepository careTaskRepository;
    private final MedicationOrderRepository medicationOrderRepository;
    private final MedicationAdministrationRepository marRepository;
    private final IpDietOrderRepository dietOrderRepository;
    private final IpServiceOrderRepository serviceOrderRepository;
    private final LabOrderRepository labOrderRepository;
    private final LabOrderService labOrderService;
    private final RadiologyOrderRepository radiologyOrderRepository;
    private final RadiologyOrderService radiologyOrderService;
    private final IpDischargeSummaryService dischargeSummaryService;
    private BbBloodRequestRepository bloodRequestRepository;
    private BbCrossmatchRepository crossmatchRepository;
    private BbBloodIssueRepository bloodIssueRepository;
    private BbTransfusionMonitorRepository transfusionRepository;
    private NursingProgressNoteRepository progressNoteRepository;
    private NursingLineTrackerRepository lineTrackerRepository;
    private IpSpecialistReferralRepository specialistReferralRepository;
    private OtSurgeryCaseRepository otSurgeryCaseRepository;

    public IpCaseSheetDossierService(
        IpAdmissionRepository admissionRepository,
        IpBedTransferRepository transferRepository,
        IpDailyRoundNoteRepository roundRepository,
        NursingCarePlanRepository carePlanRepository,
        NursingVitalsRecordRepository vitalsRepository,
        NursingCareTaskRepository careTaskRepository,
        MedicationOrderRepository medicationOrderRepository,
        MedicationAdministrationRepository marRepository,
        IpDietOrderRepository dietOrderRepository,
        IpServiceOrderRepository serviceOrderRepository,
        LabOrderRepository labOrderRepository,
        LabOrderService labOrderService,
        RadiologyOrderRepository radiologyOrderRepository,
        RadiologyOrderService radiologyOrderService,
        IpDischargeSummaryService dischargeSummaryService
    ) {
        this.admissionRepository = admissionRepository;
        this.transferRepository = transferRepository;
        this.roundRepository = roundRepository;
        this.carePlanRepository = carePlanRepository;
        this.vitalsRepository = vitalsRepository;
        this.careTaskRepository = careTaskRepository;
        this.medicationOrderRepository = medicationOrderRepository;
        this.marRepository = marRepository;
        this.dietOrderRepository = dietOrderRepository;
        this.serviceOrderRepository = serviceOrderRepository;
        this.labOrderRepository = labOrderRepository;
        this.labOrderService = labOrderService;
        this.radiologyOrderRepository = radiologyOrderRepository;
        this.radiologyOrderService = radiologyOrderService;
        this.dischargeSummaryService = dischargeSummaryService;
    }

    @Autowired(required = false)
    public void setBloodRequestRepository(BbBloodRequestRepository bloodRequestRepository) {
        this.bloodRequestRepository = bloodRequestRepository;
    }

    @Autowired(required = false)
    public void setCrossmatchRepository(BbCrossmatchRepository crossmatchRepository) {
        this.crossmatchRepository = crossmatchRepository;
    }

    @Autowired(required = false)
    public void setBloodIssueRepository(BbBloodIssueRepository bloodIssueRepository) {
        this.bloodIssueRepository = bloodIssueRepository;
    }

    @Autowired(required = false)
    public void setTransfusionRepository(BbTransfusionMonitorRepository transfusionRepository) {
        this.transfusionRepository = transfusionRepository;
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
    public void setSpecialistReferralRepository(IpSpecialistReferralRepository specialistReferralRepository) {
        this.specialistReferralRepository = specialistReferralRepository;
    }

    @Autowired(required = false)
    public void setOtSurgeryCaseRepository(OtSurgeryCaseRepository otSurgeryCaseRepository) {
        this.otSurgeryCaseRepository = otSurgeryCaseRepository;
    }

    @Transactional(readOnly = true)
    public IpCaseSheetDossierResponse getDossier(String ipid) {
        if (ipid == null || ipid.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID is required");
        }
        String cleanIpid = ipid.trim();
        IpAdmission admission = admissionRepository.findByIpidWithPatient(cleanIpid)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + cleanIpid
            ));

        String resolvedIpid = admission.getIpid();
        IpAdmissionResponse admissionDto = IpAdmissionResponse.from(admission);

        List<IpTransferResponse> transfers = transferRepository
            .findByIpidOrderByTransferredAtDescIdDesc(resolvedIpid).stream()
            .sorted(Comparator.comparing(t -> t.getTransferredAt() != null ? t.getTransferredAt() : LocalDateTime.MIN))
            .map(t -> IpTransferResponse.from(t, null))
            .toList();

        // 1. Doctor Notes grouped chronologically by date
        List<IpRoundResponse> roundResponses = roundRepository.search(resolvedIpid, null).stream()
            .sorted(Comparator.comparing(
                (IpDailyRoundNote r) -> r.getRoundDateTime() != null ? r.getRoundDateTime() : LocalDateTime.MIN
            ).thenComparing(IpDailyRoundNote::getId))
            .map(IpRoundResponse::from)
            .toList();

        Map<LocalDate, List<IpRoundResponse>> roundsByDate = new LinkedHashMap<>();
        for (IpRoundResponse r : roundResponses) {
            LocalDate day = r.roundDateTime() != null
                ? r.roundDateTime().toLocalDate()
                : (admission.getAdmitDateTime() != null ? admission.getAdmitDateTime().toLocalDate() : LocalDate.now());
            roundsByDate.computeIfAbsent(day, k -> new ArrayList<>()).add(r);
        }
        List<DoctorDayGroup> doctorDayGroups = roundsByDate.entrySet().stream()
            .map(e -> new DoctorDayGroup(e.getKey(), e.getValue()))
            .toList();

        // 2. Nursing Care Plans, Vitals, Tasks, MAR, Diet, Services
        List<NursingCarePlanResponse> carePlans = carePlanRepository.search(resolvedIpid, null, null).stream()
            .map(NursingCarePlanResponse::from)
            .toList();

        List<NursingVitalsResponse> vitals = vitalsRepository.search(resolvedIpid, null, null).stream()
            .sorted(Comparator.comparing(
                (NursingVitalsRecord v) -> v.getRecordedAt() != null ? v.getRecordedAt() : LocalDateTime.MIN
            ).thenComparing(NursingVitalsRecord::getId))
            .map(NursingVitalsResponse::from)
            .toList();

        List<NursingTaskResponse> tasks = careTaskRepository.search(resolvedIpid, null, null).stream()
            .sorted(Comparator.comparing(
                (NursingCareTask t) -> t.getDueAt() != null
                    ? t.getDueAt()
                    : (t.getCreatedAt() != null ? t.getCreatedAt() : LocalDateTime.MIN)
            ).thenComparing(NursingCareTask::getId))
            .map(NursingTaskResponse::from)
            .toList();

        List<MedicationOrderResponse> medicationOrders = medicationOrderRepository
            .search(resolvedIpid, null, null).stream()
            .map(MedicationOrderResponse::from)
            .toList();

        List<MedicationOrderResponse.MarLogItem> marLogs = marRepository
            .findByIpidOrdered(resolvedIpid).stream()
            .map(MedicationOrderResponse.MarLogItem::from)
            .toList();

        TreeSet<LocalDate> nursingDates = new TreeSet<>();
        Map<LocalDate, List<NursingVitalsResponse>> vitalsByDate = new LinkedHashMap<>();
        for (NursingVitalsResponse v : vitals) {
            LocalDate d = v.recordedAt() != null ? v.recordedAt().toLocalDate() : LocalDate.now();
            nursingDates.add(d);
            vitalsByDate.computeIfAbsent(d, k -> new ArrayList<>()).add(v);
        }
        Map<LocalDate, List<NursingTaskResponse>> tasksByDate = new LinkedHashMap<>();
        for (NursingTaskResponse t : tasks) {
            LocalDateTime ref = t.dueAt() != null ? t.dueAt() : t.completedAt();
            LocalDate d = ref != null ? ref.toLocalDate() : LocalDate.now();
            nursingDates.add(d);
            tasksByDate.computeIfAbsent(d, k -> new ArrayList<>()).add(t);
        }
        Map<LocalDate, List<MedicationOrderResponse.MarLogItem>> marByDate = new LinkedHashMap<>();
        for (MedicationOrderResponse.MarLogItem m : marLogs) {
            LocalDate d = m.scheduledDate() != null ? m.scheduledDate() : LocalDate.now();
            nursingDates.add(d);
            marByDate.computeIfAbsent(d, k -> new ArrayList<>()).add(m);
        }
        List<NursingDayGroup> nursingDayGroups = nursingDates.stream()
            .map(d -> new NursingDayGroup(
                d,
                vitalsByDate.getOrDefault(d, List.of()),
                tasksByDate.getOrDefault(d, List.of()),
                marByDate.getOrDefault(d, List.of())
            ))
            .toList();

        List<IpDietOrderResponse> dietOrders = dietOrderRepository.search(resolvedIpid, null, null).stream()
            .map(IpDietOrderResponse::from)
            .toList();

        List<IpServiceOrderResponse> serviceOrders = serviceOrderRepository.search(resolvedIpid, null, null).stream()
            .sorted(Comparator.comparing(
                (IpServiceOrder s) -> s.getScheduledAt() != null ? s.getScheduledAt() : LocalDateTime.MIN
            ).thenComparing(IpServiceOrder::getId))
            .map(IpServiceOrderResponse::from)
            .toList();

        // 3. Investigations Ordered + Lab, Radiology & Blood Bank Reports
        List<LabOrder> rawLabOrders = labOrderRepository.findByIpidWithDetails(resolvedIpid);
        List<LabOrderResponse> labReports = rawLabOrders.stream()
            .map(o -> labOrderService.getOrder(o.getId()))
            .toList();

        List<RadiologyOrder> rawRadOrders = radiologyOrderRepository.findByIpidWithDetails(resolvedIpid);
        List<RadiologyDtos.OrderResponse> radReports = rawRadOrders.stream()
            .map(o -> radiologyOrderService.getOrder(o.getId()))
            .toList();

        List<BloodBankDtos.BloodRequestResponse> bbRequests = bloodRequestRepository != null
            ? bloodRequestRepository.findByIpidOrderByRequestDateTimeAsc(resolvedIpid).stream()
                .map(BloodBankDtos.BloodRequestResponse::from)
                .toList()
            : List.of();
        List<BloodBankDtos.CrossmatchResponse> bbCrossmatches = crossmatchRepository != null
            ? crossmatchRepository.findByIpidOrderByIdAsc(resolvedIpid).stream()
                .map(BloodBankDtos.CrossmatchResponse::from)
                .toList()
            : List.of();
        List<BloodBankDtos.BloodIssueResponse> bbIssues = bloodIssueRepository != null
            ? bloodIssueRepository.findByIpidOrderByIssueDateTimeAsc(resolvedIpid).stream()
                .map(BloodBankDtos.BloodIssueResponse::from)
                .toList()
            : List.of();
        List<BloodBankDtos.TransfusionMonitorResponse> bbTransfusions = transfusionRepository != null
            ? transfusionRepository.findByIpidOrderByIdAsc(resolvedIpid).stream()
                .map(BloodBankDtos.TransfusionMonitorResponse::from)
                .toList()
            : List.of();

        List<OtSurgeryCase> otCases = otSurgeryCaseRepository != null
            ? otSurgeryCaseRepository.findByIpidDetailed(resolvedIpid)
            : List.of();

        List<InvestigationOrderItem> investigationsOrdered = buildOrderedInvestigations(
            labReports, radReports, bbRequests, serviceOrders, otCases
        );

        // 4. Discharge Summary & Phase 4 Nursing Progress Notes / Invasive Lines / Specialist Referrals
        IpDischargeSummaryResponse dischargeSummary = dischargeSummaryService.getByIpid(resolvedIpid);

        List<Phase4Dtos.NursingProgressNoteResponse> progressNotes = progressNoteRepository != null
            ? progressNoteRepository.search(resolvedIpid, null).stream()
                .map(Phase4Dtos.NursingProgressNoteResponse::from)
                .toList()
            : List.of();
        List<Phase4Dtos.NursingLineResponse> invasiveLines = lineTrackerRepository != null
            ? lineTrackerRepository.search(resolvedIpid, null, "ALL").stream()
                .map(Phase4Dtos.NursingLineResponse::from)
                .toList()
            : List.of();
        List<Phase4Dtos.SpecialistReferralResponse> referrals = specialistReferralRepository != null
            ? specialistReferralRepository.findByIpidWithAdmission(resolvedIpid).stream()
                .map(Phase4Dtos.SpecialistReferralResponse::from)
                .toList()
            : List.of();

        return new IpCaseSheetDossierResponse(
            admissionDto,
            admission.getProvisionalDiagnosis(),
            admission.getPlannedStayDays(),
            admission.getExpectedDischargeAt(),
            transfers,
            doctorDayGroups,
            carePlans,
            nursingDayGroups,
            dietOrders,
            medicationOrders,
            serviceOrders,
            investigationsOrdered,
            labReports,
            radReports,
            new BloodBankDossier(bbRequests, bbCrossmatches, bbIssues, bbTransfusions),
            dischargeSummary,
            progressNotes,
            invasiveLines,
            referrals
        );
    }

    private List<InvestigationOrderItem> buildOrderedInvestigations(
        List<LabOrderResponse> labReports,
        List<RadiologyDtos.OrderResponse> radReports,
        List<BloodBankDtos.BloodRequestResponse> bbRequests,
        List<IpServiceOrderResponse> serviceOrders,
        List<OtSurgeryCase> otCases
    ) {
        List<InvestigationOrderItem> items = new ArrayList<>();
        for (LabOrderResponse lo : labReports) {
            if (lo.tests() != null && !lo.tests().isEmpty()) {
                for (var t : lo.tests()) {
                    items.add(new InvestigationOrderItem(
                        lo.orderDateTime(),
                        "LAB",
                        lo.labOrderNo(),
                        t.testName(),
                        lo.priority(),
                        t.status() != null ? t.status() : lo.status(),
                        lo.notes()
                    ));
                }
            } else {
                items.add(new InvestigationOrderItem(
                    lo.orderDateTime(), "LAB", lo.labOrderNo(), "Laboratory Order", lo.priority(), lo.status(), lo.notes()
                ));
            }
        }
        for (RadiologyDtos.OrderResponse ro : radReports) {
            if (ro.items() != null && !ro.items().isEmpty()) {
                for (var it : ro.items()) {
                    items.add(new InvestigationOrderItem(
                        ro.orderDateTime(),
                        "RADIOLOGY",
                        ro.radOrderNo(),
                        it.studyName(),
                        ro.priority(),
                        it.itemStatus() != null ? it.itemStatus() : ro.status(),
                        ro.clinicalIndication()
                    ));
                }
            }
        }
        for (BloodBankDtos.BloodRequestResponse br : bbRequests) {
            items.add(new InvestigationOrderItem(
                br.requestDateTime(),
                "BLOOD_BANK",
                br.requestCode(),
                br.componentRequired() + " (" + br.unitsRequested() + " unit" + (br.unitsRequested() != null && br.unitsRequested() > 1 ? "s" : "") + ", " + br.patientBloodGroup() + ")",
                br.priority(),
                br.status(),
                br.indication()
            ));
        }
        for (IpServiceOrderResponse so : serviceOrders) {
            items.add(new InvestigationOrderItem(
                so.scheduledAt(),
                "PROCEDURE",
                so.orderCode(),
                so.serviceName(),
                so.priority(),
                so.status(),
                so.notes()
            ));
        }
        for (OtSurgeryCase ot : otCases) {
            items.add(new InvestigationOrderItem(
                ot.getScheduledStart() != null ? ot.getScheduledStart() : ot.getCreatedAt(),
                "SURGERY",
                ot.getOtCaseNo(),
                ot.getProcedureName() + (ot.getPrimarySurgeon() != null ? " (" + ot.getPrimarySurgeon() + ")" : ""),
                ot.getPriority(),
                ot.getStatus(),
                ot.getPreOpDiagnosis()
            ));
        }
        items.sort(Comparator.comparing(
            (InvestigationOrderItem i) -> i.orderedAt() != null ? i.orderedAt() : LocalDateTime.MIN
        ));
        return items;
    }
}
