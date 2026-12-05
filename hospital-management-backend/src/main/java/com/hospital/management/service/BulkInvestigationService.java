package com.hospital.management.service;

import com.hospital.management.dto.BulkInvestigationGenerateRequest;
import com.hospital.management.dto.BulkInvestigationGenerateResponse;
import com.hospital.management.dto.BulkInvestigationSummaryResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class BulkInvestigationService {

    private final OpConsultationRepository consultationRepository;
    private final IpAdmissionRepository admissionRepository;
    private final OpBillRepository opBillRepository;
    private final OpBillItemRepository opBillItemRepository;
    private final IpChargeRepository ipChargeRepository;
    private final LabTestRepository labTestRepository;
    private final LabOrderRepository labOrderRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final OpBillingService opBillingService;
    private final LabOrderService labOrderService;

    public BulkInvestigationService(
        OpConsultationRepository consultationRepository,
        IpAdmissionRepository admissionRepository,
        OpBillRepository opBillRepository,
        OpBillItemRepository opBillItemRepository,
        IpChargeRepository ipChargeRepository,
        LabTestRepository labTestRepository,
        LabOrderRepository labOrderRepository,
        ServiceMasterRepository serviceMasterRepository,
        OpBillingService opBillingService,
        LabOrderService labOrderService
    ) {
        this.consultationRepository = consultationRepository;
        this.admissionRepository = admissionRepository;
        this.opBillRepository = opBillRepository;
        this.opBillItemRepository = opBillItemRepository;
        this.ipChargeRepository = ipChargeRepository;
        this.labTestRepository = labTestRepository;
        this.labOrderRepository = labOrderRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.opBillingService = opBillingService;
        this.labOrderService = labOrderService;
    }

    @Transactional(readOnly = true)
    public BulkInvestigationSummaryResponse getSummary(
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

        List<BulkInvestigationSummaryResponse.EncounterCandidate> candidates = "IP".equals(encounter)
            ? loadIpCandidates(fromDate, toDate, sourceFilter, normSpec, normSearch)
            : loadOpCandidates(fromDate, toDate, sourceFilter, normSpec, normSearch);

        long actualCount = candidates.stream().filter(c -> "ACTUAL".equalsIgnoreCase(c.dataSource())).count();
        long systemCount = candidates.stream().filter(c -> "SYSTEM".equalsIgnoreCase(c.dataSource())).count();

        List<BulkInvestigationSummaryResponse.InvestigationOption> investigations = labTestRepository
            .findAllWithDepartment()
            .stream()
            .filter(LabTest::isActive)
            .sorted(Comparator
                .comparing((LabTest t) -> t.getDepartment() != null && t.getDepartment().getDisplayOrder() != null
                    ? t.getDepartment().getDisplayOrder() : 999)
                .thenComparing(LabTest::getTestName))
            .map(t -> new BulkInvestigationSummaryResponse.InvestigationOption(
                t.getId(),
                t.getTestCode(),
                t.getTestName(),
                t.getDepartment() != null ? t.getDepartment().getId() : null,
                t.getDepartment() != null ? t.getDepartment().getCode() : null,
                t.getDepartment() != null ? t.getDepartment().getName() : null,
                t.getTestType()
            ))
            .toList();

        return new BulkInvestigationSummaryResponse(
            encounter,
            candidates.size(),
            actualCount,
            systemCount,
            candidates,
            investigations
        );
    }

    @Transactional
    public BulkInvestigationGenerateResponse generate(BulkInvestigationGenerateRequest request) {
        String encounter = normalizeEncounter(request.encounterType());
        List<Long> distinctTestIds = request.testIds().stream().filter(Objects::nonNull).distinct().toList();
        if (distinctTestIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one lab investigation");
        }

        List<LabTest> tests = new ArrayList<>();
        for (Long testId : distinctTestIds) {
            LabTest test = labTestRepository.findDetailedById(testId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId));
            tests.add(test);
        }

        Map<Long, ServiceMaster> servicesByLabTestId = new HashMap<>();
        serviceMasterRepository.findAll().forEach(s -> {
            if (s.getLabTest() != null) {
                servicesByLabTestId.putIfAbsent(s.getLabTest().getId(), s);
            }
        });

        boolean skipExisting = request.skipExisting() == null || Boolean.TRUE.equals(request.skipExisting());
        int targetCount = request.count() != null && request.count() > 0 ? Math.min(request.count(), 500) : 10;

        if ("IP".equals(encounter)) {
            return processBulkIp(request, tests, distinctTestIds, servicesByLabTestId, skipExisting, targetCount);
        }
        return processBulkOp(request, tests, distinctTestIds, servicesByLabTestId, skipExisting, targetCount);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabOrderResponse> getRecentBulkOrders(String encounterType, String search, int page, int size) {
        String encounter = normalizeEncounter(encounterType);
        return labOrderService.listByEncounter(encounter, search, null, null, "FREE", page, size);
    }

    private BulkInvestigationGenerateResponse processBulkOp(
        BulkInvestigationGenerateRequest request,
        List<LabTest> tests,
        List<Long> distinctTestIds,
        Map<Long, ServiceMaster> servicesByLabTestId,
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
                ? new HashSet<>(labOrderRepository.findDistinctOpidsWithOrders())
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No eligible OP visits found for bulk investigation generation");
        }

        LocalDateTime targetDateTime = request.entryDateTime() != null ? request.entryDateTime() : LocalDateTime.now();
        LocalDate targetDate = targetDateTime.toLocalDate();
        List<LabOrderResponse> generatedOrders = new ArrayList<>();
        int billsCreated = 0;
        int testsReported = 0;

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
            bill.setRemarks("Bulk Free OP Investigation");
            OpBill savedBill = opBillRepository.save(bill);

            List<OpBillItem> billItems = new ArrayList<>(tests.size());
            for (LabTest test : tests) {
                ServiceMaster svc = servicesByLabTestId.get(test.getId());
                OpBillItem item = new OpBillItem();
                item.setOpBill(savedBill);
                item.setService(svc);
                item.setItemCode(svc != null ? svc.getCode() : test.getTestCode());
                item.setItemName(test.getTestName());
                item.setCategoryName(svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Laboratory");
                item.setQuantity(1);
                item.setUnitPrice(BigDecimal.ZERO);
                item.setDiscountAmount(BigDecimal.ZERO);
                item.setNetAmount(BigDecimal.ZERO);
                item.setLabTestId(test.getId());
                billItems.add(item);
            }
            opBillItemRepository.saveAll(billItems);
            billsCreated++;

            LabOrderResponse orderRes = labOrderService.createAutoVerifiedFreeOrder(
                "OP",
                p,
                c,
                null,
                c.getDoctor(),
                savedBill.getBillNo(),
                request.enteredBy(),
                request.verifiedBy(),
                distinctTestIds,
                targetDateTime
            );
            generatedOrders.add(orderRes);
            testsReported += orderRes.tests().size();
        }

        return new BulkInvestigationGenerateResponse(
            "OP",
            targets.size(),
            billsCreated,
            generatedOrders.size(),
            testsReported,
            generatedOrders
        );
    }

    private BulkInvestigationGenerateResponse processBulkIp(
        BulkInvestigationGenerateRequest request,
        List<LabTest> tests,
        List<Long> distinctTestIds,
        Map<Long, ServiceMaster> servicesByLabTestId,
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
                ? new HashSet<>(labOrderRepository.findDistinctIpidsWithOrders())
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No eligible IP admissions found for bulk investigation generation");
        }

        LocalDateTime now = request.entryDateTime() != null ? request.entryDateTime() : LocalDateTime.now();
        List<LabOrderResponse> generatedOrders = new ArrayList<>();
        int chargesCreated = 0;
        int testsReported = 0;

        for (IpAdmission adm : targets) {
            Patient p = adm.getPatient();
            Long firstChargeId = null;

            for (LabTest test : tests) {
                ServiceMaster svc = servicesByLabTestId.get(test.getId());
                IpCharge charge = new IpCharge();
                charge.setIpAdmission(adm);
                charge.setIpid(adm.getIpid());
                charge.setPatient(p);
                charge.setChargeDate(now);
                charge.setCreatedAt(now);
                charge.setService(svc);
                charge.setItemCode(svc != null ? svc.getCode() : test.getTestCode());
                charge.setDescription(test.getTestName() + " (Bulk Free)");
                charge.setCategoryName(svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Laboratory");
                charge.setWardName(adm.getWardName());
                charge.setBedNumber(adm.getBedNumber());
                charge.setQuantity(1);
                charge.setUnitPrice(BigDecimal.ZERO);
                charge.setDiscountAmount(BigDecimal.ZERO);
                charge.setNetAmount(BigDecimal.ZERO);
                charge.setSourceType("LAB");
                charge.setLabTestId(test.getId());
                IpCharge savedCharge = ipChargeRepository.save(charge);
                if (firstChargeId == null) {
                    firstChargeId = savedCharge.getId();
                }
                chargesCreated++;
            }

            LabOrderResponse orderRes = labOrderService.createAutoVerifiedFreeOrder(
                "IP",
                p,
                null,
                adm,
                adm.getDoctor(),
                firstChargeId != null ? "CHG-" + firstChargeId : null,
                request.enteredBy(),
                request.verifiedBy(),
                distinctTestIds,
                now
            );
            generatedOrders.add(orderRes);
            testsReported += orderRes.tests().size();
        }

        return new BulkInvestigationGenerateResponse(
            "IP",
            targets.size(),
            chargesCreated,
            generatedOrders.size(),
            testsReported,
            generatedOrders
        );
    }

    private List<BulkInvestigationSummaryResponse.EncounterCandidate> loadOpCandidates(
        LocalDate fromDate,
        LocalDate toDate,
        String sourceFilter,
        String specialization,
        String search
    ) {
        Set<String> existingOpids = new HashSet<>(labOrderRepository.findDistinctOpidsWithOrders());
        return consultationRepository
            .findForReport(null, sourceFilter, fromDate, toDate, specialization, null, null, null, null, null, null)
            .stream()
            .filter(c -> matchesSearch(c.getOpid(), c.getPatient(), c.getDoctor(), search))
            .map(c -> {
                Patient p = c.getPatient();
                return new BulkInvestigationSummaryResponse.EncounterCandidate(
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

    private List<BulkInvestigationSummaryResponse.EncounterCandidate> loadIpCandidates(
        LocalDate fromDate,
        LocalDate toDate,
        String sourceFilter,
        String specialization,
        String search
    ) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        Set<String> existingIpids = new HashSet<>(labOrderRepository.findDistinctIpidsWithOrders());

        return admissionRepository.findForReport(fromDt, toDt).stream()
            .filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus()))
            .filter(a -> sourceFilter == null || sourceFilter.equalsIgnoreCase(a.getDataSource()))
            .filter(a -> specialization == null || specialization.equalsIgnoreCase(a.getSpecialization()))
            .filter(a -> matchesSearch(a.getIpid(), a.getPatient(), a.getDoctor(), search))
            .map(a -> {
                Patient p = a.getPatient();
                return new BulkInvestigationSummaryResponse.EncounterCandidate(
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
