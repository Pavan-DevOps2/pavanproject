package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos.*;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyModality;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.entity.RadiologyOrderItem;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.RadiologyModalityRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.hospital.management.service.RadiologyMasterService.trimToNull;

@Service
public class RadiologyOrderService {

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_ENCOUNTERS = Set.of("OP", "IP");
    private static final Set<String> VALID_PRIORITIES = Set.of("ROUTINE", "STAT");
    private static final Set<String> VALID_CONTRAST = Set.of("NONE", "IV", "ORAL", "BOTH");
    private static final Set<String> VALID_PREGNANCY = Set.of("N/A", "NEGATIVE", "PREGNANT_CAUTION");

    private final RadiologyOrderRepository orderRepository;
    private final RadiologyOrderItemRepository itemRepository;
    private final RadiologyStudyRepository studyRepository;
    private final RadiologyModalityRepository modalityRepository;
    private final PatientRepository patientRepository;
    private final OpConsultationRepository consultationRepository;
    private final IpAdmissionRepository ipAdmissionRepository;

    public RadiologyOrderService(
        RadiologyOrderRepository orderRepository,
        RadiologyOrderItemRepository itemRepository,
        RadiologyStudyRepository studyRepository,
        RadiologyModalityRepository modalityRepository,
        PatientRepository patientRepository,
        OpConsultationRepository consultationRepository,
        IpAdmissionRepository ipAdmissionRepository
    ) {
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
        this.studyRepository = studyRepository;
        this.modalityRepository = modalityRepository;
        this.patientRepository = patientRepository;
        this.consultationRepository = consultationRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
    }

    @Transactional
    public OrderResponse createOrder(OrderCreateRequest req) {
        String encounterType = req.encounterType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_ENCOUNTERS.contains(encounterType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP");
        }
        String priority = req.priority() == null || req.priority().isBlank()
            ? "ROUTINE"
            : req.priority().trim().toUpperCase(Locale.ROOT);
        if (!VALID_PRIORITIES.contains(priority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Priority must be ROUTINE or STAT");
        }

        Patient patient = patientRepository.findById(req.patientId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        OpConsultation consultation = null;
        IpAdmission admission = null;
        String opid = trimToNull(req.opid());
        String ipid = trimToNull(req.ipid());
        String wardName = null;
        String bedNumber = null;
        String orderingDoctor = trimToNull(req.orderingDoctor());

        if ("OP".equals(encounterType)) {
            if (opid != null) {
                consultation = consultationRepository.findByOpid(opid).orElse(null);
            }
            if (opid == null) opid = patient.getOpid();
            if (orderingDoctor == null) {
                orderingDoctor = consultation != null ? consultation.getDoctor() : patient.getDoctor();
            }
        } else {
            if (req.ipAdmissionId() != null) {
                admission = ipAdmissionRepository.findById(req.ipAdmissionId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
            } else if (ipid != null) {
                final String requestedIpid = ipid;
                admission = ipAdmissionRepository.findByIpidWithPatient(requestedIpid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + requestedIpid));
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP admission is required for IP radiology order");
            }
            ipid = admission.getIpid();
            opid = admission.getOpid();
            wardName = admission.getWardName();
            bedNumber = admission.getBedNumber();
            if (orderingDoctor == null) orderingDoctor = admission.getDoctor();
        }

        LocalDate today = LocalDate.now();
        RadiologyOrder order = new RadiologyOrder();
        order.setRadOrderNo(nextOrderNo(today));
        order.setAccessionNo(nextAccessionNo(today));
        order.setEncounterType(encounterType);
        order.setPatient(patient);
        order.setPmrn(patient.getPmrn());
        order.setConsultation(consultation);
        order.setOpid(opid);
        order.setIpAdmission(admission);
        order.setIpid(ipid);
        order.setWardName(wardName);
        order.setBedNumber(bedNumber);
        order.setOrderingDoctor(orderingDoctor);
        order.setOrderDateTime(LocalDateTime.now());
        order.setPriority(priority);
        order.setBillingStatus(
            req.billingStatus() == null || req.billingStatus().isBlank()
                ? "UNBILLED"
                : req.billingStatus().trim().toUpperCase(Locale.ROOT)
        );
        order.setBillRefNo(trimToNull(req.billRefNo()));
        order.setClinicalIndication(req.clinicalIndication().trim());
        order.setNotes(trimToNull(req.notes()));
        order.setStatus("ORDERED");

        RadiologyOrder savedOrder = orderRepository.save(order);
        List<RadiologyOrderItem> savedItems = new ArrayList<>();
        for (Long studyId : req.studyIds().stream().distinct().toList()) {
            RadiologyStudy study = studyRepository.findDetailedById(studyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + studyId));
            RadiologyModality mod = study.getModality();

            RadiologyOrderItem item = new RadiologyOrderItem();
            item.setRadOrder(savedOrder);
            item.setStudy(study);
            item.setStudyCode(study.getStudyCode());
            item.setStudyName(study.getStudyName());
            item.setModalityType(mod != null ? mod.getModalityType() : "XRAY");
            item.setModalityName(mod != null ? mod.getModalityName() : "Radiology");
            item.setTatHours(study.getTatHours() != null ? study.getTatHours() : 4);
            item.setModalityRoom(mod != null ? mod.getRoomLocation() : null);
            item.setItemStatus("ORDERED");
            savedItems.add(itemRepository.save(item));
        }

        return OrderResponse.from(savedOrder, savedItems);
    }

    @Transactional
    public OrderResponse createAutoVerifiedFreeOrder(
        String encounterType,
        Patient patient,
        OpConsultation consultation,
        IpAdmission admission,
        String orderingDoctor,
        String billRefNo,
        String clinicalIndication,
        String performedBy,
        String reportedBy,
        String verifiedBy,
        List<Long> studyIds,
        LocalDateTime entryDateTime
    ) {
        String encounter = encounterType == null ? "OP" : encounterType.trim().toUpperCase(Locale.ROOT);
        if (!VALID_ENCOUNTERS.contains(encounter)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP");
        }
        if (studyIds == null || studyIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one radiology study");
        }

        LocalDateTime now = entryDateTime != null ? entryDateTime : LocalDateTime.now();
        LocalDate date = now.toLocalDate();

        RadiologyOrder order = new RadiologyOrder();
        order.setRadOrderNo(nextOrderNo(date));
        order.setAccessionNo(nextAccessionNo(date));
        order.setEncounterType(encounter);
        order.setPatient(patient);
        order.setPmrn(patient.getPmrn());
        order.setConsultation(consultation);
        order.setOpid(consultation != null ? consultation.getOpid() : (admission != null ? admission.getOpid() : patient.getOpid()));
        order.setIpAdmission(admission);
        order.setIpid(admission != null ? admission.getIpid() : null);
        order.setWardName(admission != null ? admission.getWardName() : null);
        order.setBedNumber(admission != null ? admission.getBedNumber() : null);
        order.setOrderingDoctor(trimToNull(orderingDoctor) != null
            ? orderingDoctor.trim()
            : (admission != null ? admission.getDoctor() : (consultation != null ? consultation.getDoctor() : patient.getDoctor())));
        order.setOrderDateTime(now);
        order.setCreatedAt(now);
        order.setPriority("ROUTINE");
        order.setBillingStatus("FREE");
        order.setBillRefNo(trimToNull(billRefNo));
        order.setClinicalIndication(trimToNull(clinicalIndication) != null ? clinicalIndication.trim() : "Clinical evaluation");
        order.setNotes("Auto-Processed Free Radiology Order");
        order.setStatus("VERIFIED");

        RadiologyOrder savedOrder = orderRepository.save(order);

        String effPerformed = trimToNull(performedBy) != null ? performedBy.trim() : "Radiology Technician";
        String effReported = trimToNull(reportedBy) != null ? reportedBy.trim() : "Consultant Radiologist";
        String effVerified = trimToNull(verifiedBy) != null ? verifiedBy.trim() : effReported;

        List<RadiologyOrderItem> savedItems = new ArrayList<>();
        for (Long studyId : studyIds.stream().filter(Objects::nonNull).distinct().toList()) {
            RadiologyStudy study = studyRepository.findDetailedById(studyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + studyId));
            RadiologyModality mod = study.getModality();
            String modType = mod != null ? mod.getModalityType() : "XRAY";

            RadiologyOrderItem item = new RadiologyOrderItem();
            item.setRadOrder(savedOrder);
            item.setStudy(study);
            item.setStudyCode(study.getStudyCode());
            item.setStudyName(study.getStudyName());
            item.setModalityType(modType);
            item.setModalityName(mod != null ? mod.getModalityName() : "Radiology");
            item.setTatHours(study.getTatHours() != null ? study.getTatHours() : 4);
            item.setModalityRoom(mod != null ? mod.getRoomLocation() : null);
            item.setScheduledAt(now);
            item.setPerformedBy(effPerformed);
            item.setScanCompletedAt(now);
            item.setFilmsOrMediaCount(1);
            item.setTechnique(defaultTechniqueForModality(modType, study.getStudyName()));
            item.setFindings("Normal anatomical appearance and tissue architecture observed. No focal lesion, effusion, or acute abnormality identified.");
            item.setImpression("Normal " + study.getStudyName() + " study. Correlate clinically.");
            item.setReportedBy(effReported);
            item.setReportedAt(now);
            item.setVerifiedBy(effVerified);
            item.setVerifiedAt(now);
            item.setCreatedAt(now);
            item.setItemStatus("VERIFIED");
            savedItems.add(itemRepository.save(item));
        }

        return OrderResponse.from(savedOrder, savedItems);
    }

    private String defaultTechniqueForModality(String modalityType, String studyName) {
        String mod = modalityType == null ? "" : modalityType.toUpperCase(Locale.ROOT);
        return switch (mod) {
            case "CT" -> "Standard non-contrast axial helical CT acquisition with multiplanar reconstructions for " + studyName + ".";
            case "MRI" -> "Multiplanar, multisequence MRI protocol acquired for " + studyName + ".";
            case "USG", "ULTRASOUND" -> "Real-time B-mode grey-scale and Doppler ultrasonography for " + studyName + ".";
            case "ECG", "ECHO" -> "Standard 12-lead / transthoracic cardiac evaluation for " + studyName + ".";
            default -> "Standard diagnostic radiographic projection(s) acquired for " + studyName + ".";
        };
    }

    @Transactional
    public void markOrderBilledByRef(String existingRefNo, String newBillRefNo) {
        if (existingRefNo == null || existingRefNo.isBlank()) return;
        orderRepository.findFirstByBillRefNoIgnoreCase(existingRefNo.trim()).ifPresent(o -> {
            o.setBillingStatus("BILLED");
            if (newBillRefNo != null && !newBillRefNo.isBlank()) {
                o.setBillRefNo(newBillRefNo.trim());
            }
            orderRepository.save(o);
        });
    }

    @Transactional(readOnly = true)
    public LabPageResponse<OrderResponse> listOrders(
        String encounterType,
        String status,
        String priority,
        String billingStatus,
        String modalityType,
        LocalDate fromDate,
        LocalDate toDate,
        String q,
        int page,
        int size
    ) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        List<RadiologyOrder> all = orderRepository.search(
            trimToNull(encounterType),
            trimToNull(status),
            trimToNull(priority),
            trimToNull(billingStatus),
            fromDt,
            toDt,
            trimToNull(q)
        );
        List<OrderResponse> hydrated = hydrateOrders(all);
        String modFilter = trimToNull(modalityType);
        if (modFilter != null) {
            hydrated = hydrated.stream()
                .filter(o -> o.items().stream().anyMatch(it -> modFilter.equalsIgnoreCase(it.modalityType())))
                .toList();
        }

        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int total = hydrated.size();
        int fromIdx = safePage * safeSize;
        List<OrderResponse> slice = fromIdx >= total ? List.of() : hydrated.subList(fromIdx, Math.min(fromIdx + safeSize, total));
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        return new LabPageResponse<>(slice, safePage, safeSize, total, totalPages);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        RadiologyOrder order = orderRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology order not found"));
        return OrderResponse.from(order, itemRepository.findByRadOrderIdOrderByIdAsc(order.getId()));
    }

    @Transactional
    public OrderResponse scheduleItem(Long itemId, ScheduleItemRequest req) {
        RadiologyOrderItem item = itemRepository.findDetailedById(itemId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study item not found"));
        ensureNotVerifiedOrCancelled(item);

        applySafetyFields(
            item,
            req.contrastUsed(),
            req.contrastDetails(),
            req.allergyScreened(),
            req.renalCreatinineEgfr(),
            req.pregnancyScreened(),
            req.consentObtained()
        );

        item.setScheduledAt(req.scheduledAt() != null ? req.scheduledAt() : LocalDateTime.now());
        if (trimToNull(req.modalityRoom()) != null) {
            item.setModalityRoom(req.modalityRoom().trim());
        }
        if (req.portableScan() != null) {
            item.setPortableScan(req.portableScan());
        }
        if ("ORDERED".equalsIgnoreCase(item.getItemStatus())) {
            item.setItemStatus("SCHEDULED");
        }
        itemRepository.save(item);
        return syncAndReturnOrder(item.getRadOrder());
    }

    @Transactional
    public OrderResponse completeScan(Long itemId, ScanCompleteRequest req) {
        RadiologyOrderItem item = itemRepository.findDetailedById(itemId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study item not found"));
        ensureNotVerifiedOrCancelled(item);

        applySafetyFields(
            item,
            req.contrastUsed(),
            req.contrastDetails(),
            req.allergyScreened(),
            req.renalCreatinineEgfr(),
            req.pregnancyScreened(),
            req.consentObtained()
        );

        validatePreScanSafety(item);

        item.setPerformedBy(req.performedBy().trim());
        item.setScanCompletedAt(req.scanCompletedAt() != null ? req.scanCompletedAt() : LocalDateTime.now());
        item.setExposureOrDoseNotes(trimToNull(req.exposureOrDoseNotes()));
        item.setFilmsOrMediaCount(req.filmsOrMediaCount() != null ? req.filmsOrMediaCount() : 0);
        item.setPacsOrImageLink(trimToNull(req.pacsOrImageLink()));
        item.setTechnicianNotes(trimToNull(req.technicianNotes()));
        if ("ORDERED".equalsIgnoreCase(item.getItemStatus()) || "SCHEDULED".equalsIgnoreCase(item.getItemStatus())) {
            item.setItemStatus("SCAN_COMPLETED");
        }
        itemRepository.save(item);
        return syncAndReturnOrder(item.getRadOrder());
    }

    @Transactional
    public OrderResponse saveReport(Long itemId, ReportEntryRequest req) {
        RadiologyOrderItem item = itemRepository.findDetailedById(itemId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study item not found"));
        if ("CANCELLED".equalsIgnoreCase(item.getItemStatus()) || "VERIFIED".equalsIgnoreCase(item.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot edit report on verified or cancelled scan");
        }
        if ("ORDERED".equalsIgnoreCase(item.getItemStatus()) || "SCHEDULED".equalsIgnoreCase(item.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complete scan acquisition before entering radiology report");
        }

        boolean critical = Boolean.TRUE.equals(req.criticalFinding());
        if (critical && trimToNull(req.criticalNotifiedTo()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Specify who was notified for critical finding alerts");
        }

        item.setTechnique(req.technique().trim());
        item.setFindings(req.findings().trim());
        item.setImpression(req.impression().trim());
        item.setRecommendation(trimToNull(req.recommendation()));
        item.setCriticalFinding(critical);
        item.setCriticalNotifiedTo(trimToNull(req.criticalNotifiedTo()));
        item.setReportedBy(req.reportedBy().trim());
        item.setReportedAt(LocalDateTime.now());
        item.setItemStatus("REPORTED");
        itemRepository.save(item);
        return syncAndReturnOrder(item.getRadOrder());
    }

    @Transactional
    public OrderResponse verifyReport(Long itemId, VerifyReportRequest req) {
        RadiologyOrderItem item = itemRepository.findDetailedById(itemId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study item not found"));
        if ("CANCELLED".equalsIgnoreCase(item.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot verify a cancelled scan");
        }
        if ("ORDERED".equalsIgnoreCase(item.getItemStatus()) || "SCHEDULED".equalsIgnoreCase(item.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Scan must be completed before verification");
        }

        if (trimToNull(req.technique()) != null) item.setTechnique(req.technique().trim());
        if (trimToNull(req.findings()) != null) item.setFindings(req.findings().trim());
        if (trimToNull(req.impression()) != null) item.setImpression(req.impression().trim());
        if (req.recommendation() != null) item.setRecommendation(trimToNull(req.recommendation()));
        if (req.criticalFinding() != null) item.setCriticalFinding(req.criticalFinding());
        if (req.criticalNotifiedTo() != null) item.setCriticalNotifiedTo(trimToNull(req.criticalNotifiedTo()));

        if (trimToNull(item.getFindings()) == null || trimToNull(item.getImpression()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Findings and Impression are required to verify report");
        }
        if (item.isCriticalFinding() && trimToNull(item.getCriticalNotifiedTo()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Specify critical finding notification recipient before verification");
        }
        if (trimToNull(item.getReportedBy()) == null) {
            item.setReportedBy(req.verifiedBy().trim());
            item.setReportedAt(LocalDateTime.now());
        }

        item.setVerifiedBy(req.verifiedBy().trim());
        item.setVerifiedAt(LocalDateTime.now());
        item.setItemStatus("VERIFIED");
        itemRepository.save(item);
        return syncAndReturnOrder(item.getRadOrder());
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(
        LocalDate fromDate,
        LocalDate toDate,
        String encounterType,
        String patientSource
    ) {
        LocalDate effTo = toDate == null ? LocalDate.now() : toDate;
        LocalDate effFrom = fromDate == null ? effTo : fromDate;

        List<OrderResponse> orders = fetchScopedOrders(effFrom, effTo, encounterType, patientSource)
            .stream()
            .filter(o -> !"CANCELLED".equalsIgnoreCase(o.status()))
            .toList();

        long opOrders = orders.stream().filter(o -> "OP".equalsIgnoreCase(o.encounterType())).count();
        long ipOrders = orders.stream().filter(o -> "IP".equalsIgnoreCase(o.encounterType())).count();
        long statOrders = orders.stream().filter(o -> "STAT".equalsIgnoreCase(o.priority())).count();
        long criticalFindings = orders.stream().filter(OrderResponse::hasCriticalFinding).count();
        long overdueTatCount = orders.stream().filter(OrderResponse::hasOverdueTat).count();

        long pendingScanQueue = 0;
        long pendingReportingQueue = 0;
        long verifiedCount = 0;

        Map<String, ModalityAccumulator> matrixMap = new LinkedHashMap<>();
        for (RadiologyModality mod : modalityRepository.search(null, true)) {
            matrixMap.computeIfAbsent(
                mod.getModalityType().toUpperCase(Locale.ROOT),
                k -> new ModalityAccumulator(k, mod.getModalityName())
            );
        }

        for (OrderResponse o : orders) {
            boolean isStat = "STAT".equalsIgnoreCase(o.priority());
            for (OrderItemResponse it : o.items()) {
                String st = it.itemStatus();
                if ("ORDERED".equalsIgnoreCase(st) || "SCHEDULED".equalsIgnoreCase(st)) pendingScanQueue++;
                else if ("SCAN_COMPLETED".equalsIgnoreCase(st) || "REPORTED".equalsIgnoreCase(st)) pendingReportingQueue++;
                else if ("VERIFIED".equalsIgnoreCase(st)) verifiedCount++;

                String modKey = it.modalityType() != null ? it.modalityType().toUpperCase(Locale.ROOT) : "OTHER";
                ModalityAccumulator acc = matrixMap.computeIfAbsent(modKey, k -> new ModalityAccumulator(k, it.modalityName()));
                acc.total++;
                switch (st.toUpperCase(Locale.ROOT)) {
                    case "ORDERED" -> acc.ordered++;
                    case "SCHEDULED" -> acc.scheduled++;
                    case "SCAN_COMPLETED" -> acc.scanCompleted++;
                    case "REPORTED" -> acc.reported++;
                    case "VERIFIED" -> {
                        acc.verified++;
                        if (o.orderDateTime() != null && it.verifiedAt() != null) {
                            double hrs = Math.max(0.0, Duration.between(o.orderDateTime(), it.verifiedAt()).toMinutes() / 60.0);
                            acc.tatSumHours += hrs;
                            acc.tatSamples++;
                        }
                    }
                    default -> {}
                }
                if (isStat && !"VERIFIED".equalsIgnoreCase(st) && !"CANCELLED".equalsIgnoreCase(st)) {
                    acc.statPending++;
                }
            }
        }

        List<ModalityMatrixRow> matrix = matrixMap.values().stream()
            .map(ModalityAccumulator::toRow)
            .toList();

        List<OrderResponse> urgentQueue = orders.stream()
            .filter(o -> !"VERIFIED".equalsIgnoreCase(o.status()))
            .filter(o -> "STAT".equalsIgnoreCase(o.priority()) || o.hasOverdueTat())
            .limit(20)
            .toList();

        List<OrderResponse> criticalAlerts = orders.stream()
            .filter(OrderResponse::hasCriticalFinding)
            .limit(20)
            .toList();

        return new DashboardResponse(
            effFrom,
            effTo,
            orders.size(),
            opOrders,
            ipOrders,
            pendingScanQueue,
            pendingReportingQueue,
            verifiedCount,
            statOrders,
            criticalFindings,
            overdueTatCount,
            matrix,
            urgentQueue,
            criticalAlerts
        );
    }

    @Transactional(readOnly = true)
    public ReportSummaryResponse getReportSummary(
        LocalDate fromDate,
        LocalDate toDate,
        String encounterType,
        String modalityType,
        String status,
        String priority,
        String patientSource,
        String groupBy
    ) {
        LocalDate effTo = toDate == null ? LocalDate.now() : toDate;
        LocalDate effFrom = fromDate == null ? effTo.minusDays(7) : fromDate;

        List<OrderResponse> orders = fetchScopedOrders(effFrom, effTo, encounterType, patientSource);
        String modFilter = trimToNull(modalityType);
        String statusFilter = trimToNull(status);
        String prioFilter = trimToNull(priority);

        orders = orders.stream()
            .filter(o -> modFilter == null || o.items().stream().anyMatch(i -> modFilter.equalsIgnoreCase(i.modalityType())))
            .filter(o -> statusFilter == null || statusFilter.equalsIgnoreCase(o.status()))
            .filter(o -> prioFilter == null || prioFilter.equalsIgnoreCase(o.priority()))
            .toList();

        long totalStudies = orders.stream().mapToLong(o -> o.items().size()).sum();
        long verifiedStudies = orders.stream()
            .flatMap(o -> o.items().stream())
            .filter(i -> "VERIFIED".equalsIgnoreCase(i.itemStatus()))
            .count();
        long pendingStudies = totalStudies - verifiedStudies;
        long statOrders = orders.stream().filter(o -> "STAT".equalsIgnoreCase(o.priority())).count();
        long criticalFindings = orders.stream().filter(OrderResponse::hasCriticalFinding).count();
        long overdueTatCount = orders.stream().filter(OrderResponse::hasOverdueTat).count();

        String groupKeyMode = groupBy == null || groupBy.isBlank() ? "modality" : groupBy.trim();
        Map<String, GroupAccumulator> groups = new LinkedHashMap<>();

        for (OrderResponse o : orders) {
            if ("modality".equalsIgnoreCase(groupKeyMode) || "study".equalsIgnoreCase(groupKeyMode)) {
                Set<String> seenKeysForOrder = new HashSet<>();
                for (OrderItemResponse it : o.items()) {
                    String key = "study".equalsIgnoreCase(groupKeyMode)
                        ? (it.studyName() + " (" + it.studyCode() + ")")
                        : (it.modalityName() + " [" + it.modalityType() + "]");
                    GroupAccumulator g = groups.computeIfAbsent(key, k -> new GroupAccumulator());
                    if (seenKeysForOrder.add(key)) g.orders++;
                    g.studies++;
                    if ("VERIFIED".equalsIgnoreCase(it.itemStatus())) g.verified++;
                    if ("STAT".equalsIgnoreCase(o.priority())) g.stat++;
                    if (it.criticalFinding()) g.critical++;
                }
            } else {
                String key = switch (groupKeyMode.toLowerCase(Locale.ROOT)) {
                    case "doctor" -> o.orderingDoctor() != null ? o.orderingDoctor() : "Unassigned";
                    case "status" -> o.status();
                    case "priority" -> o.priority();
                    case "encounter" -> o.encounterType();
                    default -> o.orderDateTime() != null ? o.orderDateTime().toLocalDate().toString() : "Unknown";
                };
                GroupAccumulator g = groups.computeIfAbsent(key, k -> new GroupAccumulator());
                g.orders++;
                g.studies += o.items().size();
                g.verified += o.items().stream().filter(i -> "VERIFIED".equalsIgnoreCase(i.itemStatus())).count();
                if ("STAT".equalsIgnoreCase(o.priority())) g.stat++;
                if (o.hasCriticalFinding()) g.critical++;
            }
        }

        List<ReportGroupRow> grouped = groups.entrySet().stream()
            .map(e -> new ReportGroupRow(e.getKey(), e.getValue().orders, e.getValue().studies, e.getValue().verified, e.getValue().stat, e.getValue().critical))
            .toList();

        return new ReportSummaryResponse(
            effFrom,
            effTo,
            encounterType != null && !encounterType.isBlank() ? encounterType.toUpperCase(Locale.ROOT) : "ALL",
            orders.size(),
            totalStudies,
            verifiedStudies,
            pendingStudies,
            statOrders,
            criticalFindings,
            overdueTatCount,
            grouped,
            orders
        );
    }

    private List<OrderResponse> fetchScopedOrders(LocalDate from, LocalDate to, String encounterType, String patientSource) {
        List<RadiologyOrder> raw = orderRepository.search(
            trimToNull(encounterType),
            null,
            null,
            null,
            from.atStartOfDay(),
            to.atTime(LocalTime.MAX),
            null
        );
        List<OrderResponse> hydrated = hydrateOrders(raw);
        String src = trimToNull(patientSource);
        if (src == null || "ALL".equalsIgnoreCase(src)) {
            return hydrated;
        }
        boolean wantSystem = "SYSTEM".equalsIgnoreCase(src);
        return hydrated.stream()
            .filter(o -> o.systemGenerated() == wantSystem)
            .toList();
    }

    private void applySafetyFields(
        RadiologyOrderItem item,
        String contrastUsed,
        String contrastDetails,
        Boolean allergyScreened,
        String renalCreatinineEgfr,
        String pregnancyScreened,
        Boolean consentObtained
    ) {
        if (trimToNull(contrastUsed) != null) {
            String c = contrastUsed.trim().toUpperCase(Locale.ROOT);
            if (!VALID_CONTRAST.contains(c)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid contrastUsed value: " + c);
            }
            item.setContrastUsed(c);
        }
        if (contrastDetails != null) item.setContrastDetails(trimToNull(contrastDetails));
        if (allergyScreened != null) item.setAllergyScreened(allergyScreened);
        if (renalCreatinineEgfr != null) item.setRenalCreatinineEgfr(trimToNull(renalCreatinineEgfr));
        if (trimToNull(pregnancyScreened) != null) {
            String preg = pregnancyScreened.trim().toUpperCase(Locale.ROOT);
            if (!VALID_PREGNANCY.contains(preg)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pregnancy screening value: " + preg);
            }
            item.setPregnancyScreened(preg);
        }
        if (consentObtained != null) item.setConsentObtained(consentObtained);
    }

    private void validatePreScanSafety(RadiologyOrderItem item) {
        RadiologyStudy st = item.getStudy();
        boolean consentNeeded = st != null && st.isConsentRequired();
        boolean usingContrast = !"NONE".equalsIgnoreCase(item.getContrastUsed());

        if (consentNeeded && !item.isConsentObtained()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Signed consent is required before completing " + item.getStudyName());
        }
        if (usingContrast) {
            if (!item.isAllergyScreened()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Allergy screening must be confirmed for contrast studies");
            }
            if ("IV".equalsIgnoreCase(item.getContrastUsed()) || "BOTH".equalsIgnoreCase(item.getContrastUsed())) {
                if (trimToNull(item.getRenalCreatinineEgfr()) == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Renal Creatinine / eGFR is required for IV contrast studies");
                }
            }
        }
    }

    private void ensureNotVerifiedOrCancelled(RadiologyOrderItem item) {
        if ("VERIFIED".equalsIgnoreCase(item.getItemStatus()) || "CANCELLED".equalsIgnoreCase(item.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot modify a verified or cancelled study");
        }
    }

    private OrderResponse syncAndReturnOrder(RadiologyOrder order) {
        List<RadiologyOrderItem> items = itemRepository.findByRadOrderIdOrderByIdAsc(order.getId());
        order.setStatus(deriveOrderStatus(items));
        RadiologyOrder saved = orderRepository.save(order);
        return OrderResponse.from(saved, items);
    }

    private String deriveOrderStatus(List<RadiologyOrderItem> items) {
        if (items.isEmpty()) return "ORDERED";
        if (items.stream().allMatch(i -> "CANCELLED".equalsIgnoreCase(i.getItemStatus()))) return "CANCELLED";
        List<RadiologyOrderItem> active = items.stream()
            .filter(i -> !"CANCELLED".equalsIgnoreCase(i.getItemStatus()))
            .toList();
        if (active.stream().allMatch(i -> "VERIFIED".equalsIgnoreCase(i.getItemStatus()))) return "VERIFIED";
        if (active.stream().anyMatch(i -> "REPORTED".equalsIgnoreCase(i.getItemStatus()) || "VERIFIED".equalsIgnoreCase(i.getItemStatus()))) {
            return "REPORTED";
        }
        if (active.stream().anyMatch(i -> "SCAN_COMPLETED".equalsIgnoreCase(i.getItemStatus()))) return "SCAN_COMPLETED";
        if (active.stream().anyMatch(i -> "SCHEDULED".equalsIgnoreCase(i.getItemStatus()))) return "SCHEDULED";
        return "ORDERED";
    }

    private List<OrderResponse> hydrateOrders(List<RadiologyOrder> orders) {
        if (orders.isEmpty()) return List.of();
        List<Long> ids = orders.stream().map(RadiologyOrder::getId).toList();
        Map<Long, List<RadiologyOrderItem>> byOrder = itemRepository.findByOrderIds(ids).stream()
            .collect(Collectors.groupingBy(i -> i.getRadOrder().getId()));
        return orders.stream()
            .map(o -> OrderResponse.from(o, byOrder.getOrDefault(o.getId(), List.of())))
            .toList();
    }

    private String nextOrderNo(LocalDate date) {
        String prefix = "RAD-" + date.format(DATE_FMT) + "-";
        if (sequenceService != null) {
            return sequenceService.nextDailyCode(
                prefix,
                () -> orderRepository.findMaxOrderNoByPrefix(prefix),
                orderRepository::existsByRadOrderNo,
                4
            );
        }
        int seq = orderRepository.findMaxOrderNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (Exception ex) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", seq);
        while (orderRepository.existsByRadOrderNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private String nextAccessionNo(LocalDate date) {
        String prefix = "ACC-" + date.format(DATE_FMT) + "-";
        if (sequenceService != null) {
            return sequenceService.nextDailyCode(
                prefix,
                () -> orderRepository.findMaxAccessionNoByPrefix(prefix),
                orderRepository::existsByAccessionNo,
                4
            );
        }
        int seq = orderRepository.findMaxAccessionNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (Exception ex) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", seq);
        while (orderRepository.existsByAccessionNo(candidate)) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }

    private static class ModalityAccumulator {
        final String modalityType;
        final String modalityName;
        long ordered, scheduled, scanCompleted, reported, verified, statPending, total;
        double tatSumHours;
        long tatSamples;

        ModalityAccumulator(String modalityType, String modalityName) {
            this.modalityType = modalityType;
            this.modalityName = modalityName != null ? modalityName : modalityType;
        }

        ModalityMatrixRow toRow() {
            double avgTat = tatSamples == 0 ? 0.0 : Math.round((tatSumHours / tatSamples) * 10.0) / 10.0;
            return new ModalityMatrixRow(
                modalityType, modalityName, ordered, scheduled, scanCompleted, reported, verified, statPending, avgTat, total
            );
        }
    }

    private static class GroupAccumulator {
        long orders, studies, verified, stat, critical;
    }
}
