package com.hospital.management.service;

import com.hospital.management.dto.BulkInvestigationSummaryResponse.EncounterCandidate;
import com.hospital.management.dto.BulkRadiologyDtos.*;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class BulkRadiologyService {

    private final OpConsultationRepository consultationRepository;
    private final IpAdmissionRepository admissionRepository;
    private final OpBillRepository opBillRepository;
    private final OpBillItemRepository opBillItemRepository;
    private final IpChargeRepository ipChargeRepository;
    private final RadiologyStudyRepository studyRepository;
    private final RadiologyOrderRepository orderRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final OpBillingService opBillingService;
    private final RadiologyOrderService radiologyOrderService;

    public BulkRadiologyService(
        OpConsultationRepository consultationRepository,
        IpAdmissionRepository admissionRepository,
        OpBillRepository opBillRepository,
        OpBillItemRepository opBillItemRepository,
        IpChargeRepository ipChargeRepository,
        RadiologyStudyRepository studyRepository,
        RadiologyOrderRepository orderRepository,
        ServiceMasterRepository serviceMasterRepository,
        OpBillingService opBillingService,
        RadiologyOrderService radiologyOrderService
    ) {
        this.consultationRepository = consultationRepository;
        this.admissionRepository = admissionRepository;
        this.opBillRepository = opBillRepository;
        this.opBillItemRepository = opBillItemRepository;
        this.ipChargeRepository = ipChargeRepository;
        this.studyRepository = studyRepository;
        this.orderRepository = orderRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.opBillingService = opBillingService;
        this.radiologyOrderService = radiologyOrderService;
    }

    @Transactional(readOnly = true)
    public SummaryResponse getSummary(
        String encounterType,
        String source,
        LocalDate fromDate,
        LocalDate toDate,
        String specialization,
        String search
    ) {
        String encounter = normalizeEncounter(encounterType);
        String normSource = normalizeSource(source);
        String sourceFilter = "ALL".equals(normSource) ? null : normSource;
        String normSpec = trimToNull(specialization);
        String normSearch = trimToNull(search);

        List<EncounterCandidate> candidates = "IP".equals(encounter)
            ? loadIpCandidates(fromDate, toDate, sourceFilter, normSpec, normSearch)
            : loadOpCandidates(fromDate, toDate, sourceFilter, normSpec, normSearch);

        long actualCount = candidates.stream().filter(c -> "ACTUAL".equalsIgnoreCase(c.dataSource())).count();
        long systemCount = candidates.stream().filter(c -> "SYSTEM".equalsIgnoreCase(c.dataSource())).count();

        List<StudyOption> studies = studyRepository.search(null, null, true).stream()
            .map(s -> new StudyOption(
                s.getId(),
                s.getStudyCode(),
                s.getStudyName(),
                s.getModality() != null ? s.getModality().getModalityType() : "XRAY",
                s.getModality() != null ? s.getModality().getModalityName() : "Radiology"
            ))
            .toList();

        return new SummaryResponse(encounter, candidates.size(), actualCount, systemCount, candidates, studies);
    }

    @Transactional
    public GenerateResponse generate(GenerateRequest request) {
        String encounter = normalizeEncounter(request.encounterType());
        List<Long> distinctStudyIds = request.studyIds().stream().filter(Objects::nonNull).distinct().toList();
        if (distinctStudyIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one radiology study");
        }

        List<RadiologyStudy> studies = new ArrayList<>();
        for (Long studyId : distinctStudyIds) {
            RadiologyStudy study = studyRepository.findDetailedById(studyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + studyId));
            studies.add(study);
        }

        Map<Long, ServiceMaster> servicesByStudyId = new HashMap<>();
        serviceMasterRepository.findAll().forEach(s -> {
            if (s.getRadiologyStudy() != null) {
                servicesByStudyId.putIfAbsent(s.getRadiologyStudy().getId(), s);
            }
        });

        boolean skipExisting = request.skipExisting() == null || Boolean.TRUE.equals(request.skipExisting());
        int targetCount = request.count() != null && request.count() > 0 ? Math.min(request.count(), 500) : 10;

        if ("IP".equals(encounter)) {
            return processBulkIp(request, studies, distinctStudyIds, servicesByStudyId, skipExisting, targetCount);
        }
        return processBulkOp(request, studies, distinctStudyIds, servicesByStudyId, skipExisting, targetCount);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<RadiologyDtos.OrderResponse> getRecentBulkOrders(String encounterType, String search, int page, int size) {
        String encounter = normalizeEncounter(encounterType);
        return radiologyOrderService.listOrders(encounter, null, null, "FREE", null, null, null, search, page, size);
    }

    private GenerateResponse processBulkOp(
        GenerateRequest request,
        List<RadiologyStudy> studies,
        List<Long> distinctStudyIds,
        Map<Long, ServiceMaster> servicesByStudyId,
        boolean skipExisting,
        int targetCount
    ) {
        List<OpConsultation> targets;
        if (request.encounterIds() != null && !request.encounterIds().isEmpty()) {
            Map<Long, OpConsultation> byId = consultationRepository.findAllById(request.encounterIds()).stream()
                .collect(Collectors.toMap(OpConsultation::getId, c -> c));
            targets = request.encounterIds().stream().map(byId::get).filter(Objects::nonNull).toList();
        } else {
            String source = normalizeSource(request.source());
            String sourceFilter = "ALL".equals(source) ? null : source;
            String specFilter = trimToNull(request.specialization());
            String search = trimToNull(request.search());
            Set<String> existingOpids = skipExisting
                ? new HashSet<>(orderRepository.findDistinctOpidsWithOrders())
                : Set.of();

            targets = consultationRepository
                .findForReport(null, sourceFilter, request.fromDate(), request.toDate(), specFilter, null, null, null, null, null, null)
                .stream()
                .filter(c -> matchesSearch(c.getOpid(), c.getPatient(), c.getDoctor(), search))
                .filter(c -> !skipExisting || !existingOpids.contains(c.getOpid()))
                .limit(targetCount)
                .toList();
        }

        if (targets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No eligible OP visits found for bulk radiology generation");
        }

        LocalDateTime targetDateTime = request.entryDateTime() != null ? request.entryDateTime() : LocalDateTime.now();
        LocalDate targetDate = targetDateTime.toLocalDate();
        List<RadiologyDtos.OrderResponse> generatedOrders = new ArrayList<>();
        int billsCreated = 0;
        int studiesReported = 0;

        for (OpConsultation c : targets) {
            Patient p = c.getPatient();
            OpBill bill = new OpBill();
            bill.setBillNo(opBillingService.nextBillNo(targetDate));
            bill.setPatient(p);
            bill.setPmrn(p.getPmrn());
            bill.setConsultation(c);
            bill.setOpid(c.getOpid());
            bill.setBillDate(targetDate);
            bill.setCreatedAt(targetDateTime);
            bill.setGrossAmount(BigDecimal.ZERO);
            bill.setDiscountAmount(BigDecimal.ZERO);
            bill.setCharityAmount(BigDecimal.ZERO);
            bill.setNetAmount(BigDecimal.ZERO);
            bill.setPaidAmount(BigDecimal.ZERO);
            bill.setDueAmount(BigDecimal.ZERO);
            bill.setPaymentMode("FREE");
            bill.setStatus("PAID");
            bill.setRemarks("Bulk Free OP Radiology");
            OpBill savedBill = opBillRepository.save(bill);

            List<OpBillItem> billItems = new ArrayList<>(studies.size());
            for (RadiologyStudy st : studies) {
                ServiceMaster svc = servicesByStudyId.get(st.getId());
                OpBillItem item = new OpBillItem();
                item.setOpBill(savedBill);
                item.setService(svc);
                item.setItemCode(svc != null ? svc.getCode() : st.getStudyCode());
                item.setItemName(st.getStudyName());
                item.setCategoryName(svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Radiology");
                item.setQuantity(1);
                item.setUnitPrice(BigDecimal.ZERO);
                item.setDiscountAmount(BigDecimal.ZERO);
                item.setNetAmount(BigDecimal.ZERO);
                billItems.add(item);
            }
            opBillItemRepository.saveAll(billItems);
            billsCreated++;

            RadiologyDtos.OrderResponse orderRes = radiologyOrderService.createAutoVerifiedFreeOrder(
                "OP",
                p,
                c,
                null,
                c.getDoctor(),
                savedBill.getBillNo(),
                trimToNull(request.clinicalIndication()) != null ? request.clinicalIndication() : "Routine diagnostic evaluation",
                request.performedBy(),
                request.reportedBy(),
                request.verifiedBy(),
                distinctStudyIds,
                targetDateTime
            );
            generatedOrders.add(orderRes);
            studiesReported += orderRes.items().size();
        }

        return new GenerateResponse("OP", targets.size(), billsCreated, generatedOrders.size(), studiesReported, generatedOrders);
    }

    private GenerateResponse processBulkIp(
        GenerateRequest request,
        List<RadiologyStudy> studies,
        List<Long> distinctStudyIds,
        Map<Long, ServiceMaster> servicesByStudyId,
        boolean skipExisting,
        int targetCount
    ) {
        List<IpAdmission> targets;
        if (request.encounterIds() != null && !request.encounterIds().isEmpty()) {
            Map<Long, IpAdmission> byId = admissionRepository.findAllById(request.encounterIds()).stream()
                .collect(Collectors.toMap(IpAdmission::getId, a -> a));
            targets = request.encounterIds().stream().map(byId::get).filter(Objects::nonNull).toList();
        } else {
            LocalDateTime fromDt = request.fromDate() != null ? request.fromDate().atStartOfDay() : null;
            LocalDateTime toDt = request.toDate() != null ? request.toDate().atTime(LocalTime.MAX) : null;
            String source = normalizeSource(request.source());
            String sourceFilter = "ALL".equals(source) ? null : source;
            String specFilter = trimToNull(request.specialization());
            String search = trimToNull(request.search());
            Set<String> existingIpids = skipExisting
                ? new HashSet<>(orderRepository.findDistinctIpidsWithOrders())
                : Set.of();

            targets = admissionRepository.findForReport(fromDt, toDt).stream()
                .filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus()))
                .filter(a -> sourceFilter == null || sourceFilter.equalsIgnoreCase(a.getDataSource()))
                .filter(a -> specFilter == null || specFilter.equalsIgnoreCase(a.getSpecialization()))
                .filter(a -> matchesSearch(a.getIpid(), a.getPatient(), a.getDoctor(), search))
                .filter(a -> !skipExisting || !existingIpids.contains(a.getIpid()))
                .limit(targetCount)
                .toList();
        }

        if (targets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No eligible IP admissions found for bulk radiology generation");
        }

        LocalDateTime now = request.entryDateTime() != null ? request.entryDateTime() : LocalDateTime.now();
        List<RadiologyDtos.OrderResponse> generatedOrders = new ArrayList<>();
        int chargesCreated = 0;
        int studiesReported = 0;

        for (IpAdmission adm : targets) {
            Patient p = adm.getPatient();
            Long firstChargeId = null;

            for (RadiologyStudy st : studies) {
                ServiceMaster svc = servicesByStudyId.get(st.getId());
                IpCharge charge = new IpCharge();
                charge.setIpAdmission(adm);
                charge.setIpid(adm.getIpid());
                charge.setPatient(p);
                charge.setChargeDate(now);
                charge.setCreatedAt(now);
                charge.setService(svc);
                charge.setItemCode(svc != null ? svc.getCode() : st.getStudyCode());
                charge.setDescription(st.getStudyName() + " (Bulk Free)");
                charge.setCategoryName(svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Radiology");
                charge.setWardName(adm.getWardName());
                charge.setBedNumber(adm.getBedNumber());
                charge.setQuantity(1);
                charge.setUnitPrice(BigDecimal.ZERO);
                charge.setDiscountAmount(BigDecimal.ZERO);
                charge.setNetAmount(BigDecimal.ZERO);
                charge.setSourceType("RADIOLOGY");
                IpCharge savedCharge = ipChargeRepository.save(charge);
                if (firstChargeId == null) {
                    firstChargeId = savedCharge.getId();
                }
                chargesCreated++;
            }

            RadiologyDtos.OrderResponse orderRes = radiologyOrderService.createAutoVerifiedFreeOrder(
                "IP",
                p,
                null,
                adm,
                adm.getDoctor(),
                firstChargeId != null ? "CHG-" + firstChargeId : null,
                trimToNull(request.clinicalIndication()) != null ? request.clinicalIndication() : "Inpatient diagnostic evaluation",
                request.performedBy(),
                request.reportedBy(),
                request.verifiedBy(),
                distinctStudyIds,
                now
            );
            generatedOrders.add(orderRes);
            studiesReported += orderRes.items().size();
        }

        return new GenerateResponse("IP", targets.size(), chargesCreated, generatedOrders.size(), studiesReported, generatedOrders);
    }

    private List<EncounterCandidate> loadOpCandidates(
        LocalDate fromDate,
        LocalDate toDate,
        String sourceFilter,
        String specialization,
        String search
    ) {
        Set<String> existingOpids = new HashSet<>(orderRepository.findDistinctOpidsWithOrders());
        return consultationRepository
            .findForReport(null, sourceFilter, fromDate, toDate, specialization, null, null, null, null, null, null)
            .stream()
            .filter(c -> matchesSearch(c.getOpid(), c.getPatient(), c.getDoctor(), search))
            .map(c -> {
                Patient p = c.getPatient();
                return new EncounterCandidate(
                    c.getId(),
                    p.getId(),
                    p.getPmrn(),
                    c.getOpid(),
                    formatFullName(p),
                    p.getAge(),
                    p.getAgeUnit(),
                    p.getGender(),
                    c.getSpecialization(),
                    c.getDoctor(),
                    null,
                    null,
                    c.getDataSource() != null ? c.getDataSource() : p.getDataSource(),
                    c.getRegistrationDate(),
                    existingOpids.contains(c.getOpid())
                );
            })
            .toList();
    }

    private List<EncounterCandidate> loadIpCandidates(
        LocalDate fromDate,
        LocalDate toDate,
        String sourceFilter,
        String specialization,
        String search
    ) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        Set<String> existingIpids = new HashSet<>(orderRepository.findDistinctIpidsWithOrders());

        return admissionRepository.findForReport(fromDt, toDt).stream()
            .filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus()))
            .filter(a -> sourceFilter == null || sourceFilter.equalsIgnoreCase(a.getDataSource()))
            .filter(a -> specialization == null || specialization.equalsIgnoreCase(a.getSpecialization()))
            .filter(a -> matchesSearch(a.getIpid(), a.getPatient(), a.getDoctor(), search))
            .map(a -> {
                Patient p = a.getPatient();
                return new EncounterCandidate(
                    a.getId(),
                    p.getId(),
                    a.getPmrn(),
                    a.getIpid(),
                    formatFullName(p),
                    p.getAge(),
                    p.getAgeUnit(),
                    p.getGender(),
                    a.getSpecialization(),
                    a.getDoctor(),
                    a.getWardName(),
                    a.getBedNumber(),
                    a.getDataSource() != null ? a.getDataSource() : p.getDataSource(),
                    a.getAdmitDateTime() != null ? a.getAdmitDateTime().toLocalDate() : null,
                    existingIpids.contains(a.getIpid())
                );
            })
            .toList();
    }

    private boolean matchesSearch(String encounterNo, Patient p, String doctor, String search) {
        if (search == null) return true;
        String q = search.toLowerCase();
        String fullName = formatFullName(p).toLowerCase();
        return (encounterNo != null && encounterNo.toLowerCase().contains(q))
            || (p != null && p.getPmrn() != null && p.getPmrn().toLowerCase().contains(q))
            || fullName.contains(q)
            || (p != null && p.getMobileNumber() != null && p.getMobileNumber().contains(q))
            || (doctor != null && doctor.toLowerCase().contains(q));
    }

    private String formatFullName(Patient p) {
        if (p == null) return "";
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    private String normalizeEncounter(String encounterType) {
        String upper = encounterType == null ? "" : encounterType.trim().toUpperCase();
        if (!"OP".equals(upper) && !"IP".equals(upper)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP");
        }
        return upper;
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "ALL";
        String upper = source.trim().toUpperCase();
        return switch (upper) {
            case "ACTUAL", "SYSTEM", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
