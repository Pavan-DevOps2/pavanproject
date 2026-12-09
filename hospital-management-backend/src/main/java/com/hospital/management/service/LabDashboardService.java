package com.hospital.management.service;

import com.hospital.management.dto.LabDashboardResponse;
import com.hospital.management.dto.LabDashboardResponse.CriticalAlertRow;
import com.hospital.management.dto.LabDashboardResponse.DashboardOrderRow;
import com.hospital.management.dto.LabDashboardResponse.DepartmentMatrixRow;
import com.hospital.management.dto.LabDashboardResponse.HourlyLoadRow;
import com.hospital.management.dto.LabDashboardResponse.OutsourcedTestRow;
import com.hospital.management.dto.LabDashboardResponse.RejectedSampleRow;
import com.hospital.management.dto.LabDashboardResponse.SampleTypeRow;
import com.hospital.management.dto.LabDashboardResponse.TatBreakdown;
import com.hospital.management.dto.LabDashboardResponse.UrgentTestRow;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.LabResultValueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class LabDashboardService {

    private final LabOrderTestRepository orderTestRepository;
    private final LabResultValueRepository resultValueRepository;

    public LabDashboardService(
        LabOrderTestRepository orderTestRepository,
        LabResultValueRepository resultValueRepository
    ) {
        this.orderTestRepository = orderTestRepository;
        this.resultValueRepository = resultValueRepository;
    }

    @Transactional(readOnly = true)
    public LabDashboardResponse getDashboard(
        LocalDate fromDate,
        LocalDate toDate,
        String encounterType,
        String department,
        String sampleType
    ) {
        LocalDate effFrom = fromDate != null ? fromDate : LocalDate.now();
        LocalDate effTo = toDate != null ? toDate : effFrom;
        if (effTo.isBefore(effFrom)) {
            effTo = effFrom;
        }
        String normEncounter = normalizeEncounter(encounterType);
        String normDept = trimToNull(department);
        String normSample = trimToNull(sampleType);

        LocalDateTime fromDt = effFrom.atStartOfDay();
        LocalDateTime toDt = effTo.atTime(LocalTime.MAX);
        LocalDateTime now = LocalDateTime.now();

        List<LabOrderTest> allTestsInScope = orderTestRepository.findForDashboard(normEncounter, fromDt, toDt);

        Set<String> availableDepts = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> availableSamples = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (LabOrderTest ot : allTestsInScope) {
            if (trimToNull(ot.getDepartmentNameSnapshot()) != null) {
                availableDepts.add(ot.getDepartmentNameSnapshot().trim());
            }
            if (trimToNull(ot.getSampleNameSnapshot()) != null) {
                availableSamples.add(ot.getSampleNameSnapshot().trim());
            }
        }

        List<LabOrderTest> filteredTests = allTestsInScope.stream()
            .filter(ot -> normDept == null || normDept.equalsIgnoreCase(safeStr(ot.getDepartmentNameSnapshot())))
            .filter(ot -> normSample == null || normSample.equalsIgnoreCase(safeStr(ot.getSampleNameSnapshot())))
            .toList();

        Map<Long, List<LabResultValue>> criticalByOrderTestId = loadCriticalValuesMap(filteredTests);

        long pendingCollectionCount = 0;
        long collectedInLabCount = 0;
        long pendingVerifyCount = 0;
        long verifiedCount = 0;
        long statPendingTests = 0;
        long overdueTatCount = 0;
        long criticalAlertsCount = 0;
        long criticalUnnotifiedCount = 0;
        long rejectedSamplesCount = 0;
        long totalRedrawsCount = 0;
        long outsourcedCount = 0;
        long outsourcedPendingCount = 0;

        long orderToCollectSumMin = 0;
        long orderToCollectCount = 0;
        long collectToEnterSumMin = 0;
        long collectToEnterCount = 0;
        long enterToVerifySumMin = 0;
        long enterToVerifyCount = 0;
        long totalTatSumMin = 0;
        long verifiedWithTatCount = 0;
        long withinSlaCount = 0;
        long overdueVerifiedCount = 0;

        Map<String, DeptAcc> deptMap = new LinkedHashMap<>();
        Map<String, SampleAcc> sampleMap = new LinkedHashMap<>();
        Map<Long, OrderAcc> orderMap = new LinkedHashMap<>();
        long[] hourTests = new long[24];
        Set<Long>[] hourOrderIds = new Set[24];
        Set<Long>[] hourStatOrderIds = new Set[24];
        for (int h = 0; h < 24; h++) {
            hourOrderIds[h] = new LinkedHashSet<>();
            hourStatOrderIds[h] = new LinkedHashSet<>();
        }

        List<UrgentTestRow> urgentQueue = new ArrayList<>();
        List<CriticalAlertRow> criticalAlerts = new ArrayList<>();
        List<RejectedSampleRow> rejectedSamples = new ArrayList<>();
        List<OutsourcedTestRow> outsourcedTests = new ArrayList<>();

        for (LabOrderTest ot : filteredTests) {
            LabOrder order = ot.getLabOrder();
            String status = safeUpper(ot.getStatus(), "PENDING");
            boolean isStat = "STAT".equalsIgnoreCase(order.getPriority());
            boolean isVerified = "VERIFIED".equals(status);
            int expectedTat = ot.getLabTest() != null && ot.getLabTest().getTatHours() != null && ot.getLabTest().getTatHours() > 0
                ? ot.getLabTest().getTatHours()
                : 4;
            double elapsedHours = round1(Math.max(0L, Duration.between(order.getOrderDateTime(), now).toMinutes()) / 60.0);
            boolean isOverdueActive = !isVerified && elapsedHours > expectedTat;
            boolean isRejectedNow = Boolean.TRUE.equals(ot.getSampleRejected());
            int redraws = ot.getRedrawCount() != null ? ot.getRedrawCount() : 0;
            boolean isOutsourced = ot.getLabTest() != null && ot.getLabTest().isOutsourced();
            List<LabResultValue> critVals = criticalByOrderTestId.getOrDefault(ot.getId(), List.of());
            boolean hasCrit = !critVals.isEmpty();

            switch (status) {
                case "PENDING" -> pendingCollectionCount++;
                case "COLLECTED" -> collectedInLabCount++;
                case "ENTERED" -> pendingVerifyCount++;
                case "VERIFIED" -> verifiedCount++;
                default -> pendingCollectionCount++;
            }
            if (isStat && !isVerified) statPendingTests++;
            if (isOverdueActive) overdueTatCount++;
            if (hasCrit) {
                criticalAlertsCount++;
                if (trimToNull(ot.getCriticalNotifiedTo()) == null) {
                    criticalUnnotifiedCount++;
                }
            }
            if (isRejectedNow) rejectedSamplesCount++;
            if (redraws > 0) totalRedrawsCount++;
            if (isOutsourced) {
                outsourcedCount++;
                if (!isVerified) outsourcedPendingCount++;
            }

            // Stage-wise TAT calculations
            if (ot.getCollectedAt() != null) {
                orderToCollectSumMin += Math.max(0L, Duration.between(order.getOrderDateTime(), ot.getCollectedAt()).toMinutes());
                orderToCollectCount++;
            }
            if (ot.getCollectedAt() != null && ot.getEnteredAt() != null) {
                collectToEnterSumMin += Math.max(0L, Duration.between(ot.getCollectedAt(), ot.getEnteredAt()).toMinutes());
                collectToEnterCount++;
            }
            if (ot.getEnteredAt() != null && ot.getVerifiedAt() != null) {
                enterToVerifySumMin += Math.max(0L, Duration.between(ot.getEnteredAt(), ot.getVerifiedAt()).toMinutes());
                enterToVerifyCount++;
            }
            long verifiedTatMin = 0;
            boolean hasVerifiedTat = false;
            if (isVerified && ot.getVerifiedAt() != null) {
                verifiedTatMin = Math.max(0L, Duration.between(order.getOrderDateTime(), ot.getVerifiedAt()).toMinutes());
                totalTatSumMin += verifiedTatMin;
                verifiedWithTatCount++;
                hasVerifiedTat = true;
                if ((verifiedTatMin / 60.0) <= expectedTat) {
                    withinSlaCount++;
                } else {
                    overdueVerifiedCount++;
                }
            }

            // Department Matrix accumulation
            String deptName = trimToNull(ot.getDepartmentNameSnapshot()) != null ? ot.getDepartmentNameSnapshot().trim() : "General Lab";
            DeptAcc dAcc = deptMap.computeIfAbsent(deptName, DeptAcc::new);
            dAcc.add(status, isStat && !isVerified, isOverdueActive, hasVerifiedTat ? verifiedTatMin : null);

            // Sample Type accumulation
            String sName = trimToNull(ot.getSampleNameSnapshot()) != null ? ot.getSampleNameSnapshot().trim() : "Unspecified Sample";
            String sCode = trimToNull(ot.getSampleCodeSnapshot()) != null ? ot.getSampleCodeSnapshot().trim() : "-";
            SampleAcc sAcc = sampleMap.computeIfAbsent(sName, k -> new SampleAcc(sName, sCode));
            sAcc.add(status, isRejectedNow);

            // Hourly load accumulation
            int hour = order.getOrderDateTime().getHour();
            hourTests[hour]++;
            hourOrderIds[hour].add(order.getId());
            if (isStat) hourStatOrderIds[hour].add(order.getId());

            // Order summary accumulation
            OrderAcc oAcc = orderMap.computeIfAbsent(order.getId(), id -> new OrderAcc(order));
            oAcc.addTest(ot, isOverdueActive, hasCrit, isRejectedNow, isOutsourced);

            String patientName = formatPatientName(order.getPatient());
            String visitRef = "IP".equalsIgnoreCase(order.getEncounterType()) ? safeStr(order.getIpid()) : safeStr(order.getOpid());
            String wardBed = "IP".equalsIgnoreCase(order.getEncounterType())
                ? Stream.of(order.getWardName(), order.getBedNumber()).filter(Objects::nonNull).filter(s -> !s.isBlank()).collect(Collectors.joining(" / "))
                : "-";
            if (wardBed.isBlank()) wardBed = "-";

            if (!isVerified && (isStat || isOverdueActive)) {
                urgentQueue.add(new UrgentTestRow(
                    order.getId(),
                    ot.getId(),
                    order.getLabOrderNo(),
                    order.getEncounterType(),
                    patientName,
                    order.getPmrn(),
                    visitRef,
                    wardBed,
                    ot.getTestNameSnapshot(),
                    deptName,
                    ot.getSampleBarcode(),
                    order.getPriority(),
                    status,
                    expectedTat,
                    elapsedHours,
                    isOverdueActive,
                    order.getOrderDateTime()
                ));
            }

            if (hasCrit) {
                String critSummary = critVals.stream()
                    .map(v -> v.getParameterNameSnapshot() + ": " + safeStr(v.getResultValue())
                        + (trimToNull(v.getUnitSnapshot()) != null ? " " + v.getUnitSnapshot() : "")
                        + " (" + v.getAbnormalFlag() + ")")
                    .collect(Collectors.joining("; "));
                criticalAlerts.add(new CriticalAlertRow(
                    order.getId(),
                    ot.getId(),
                    order.getLabOrderNo(),
                    order.getEncounterType(),
                    patientName,
                    order.getPmrn(),
                    visitRef,
                    wardBed,
                    order.getOrderingDoctor(),
                    ot.getTestNameSnapshot(),
                    deptName,
                    ot.getSampleBarcode(),
                    status,
                    critSummary,
                    ot.getCriticalNotifiedTo(),
                    ot.getCriticalNotifiedAt(),
                    ot.getCriticalNotifiedBy(),
                    ot.getCriticalNotificationNote(),
                    ot.getVerifiedAt()
                ));
            }

            if (isRejectedNow || redraws > 0) {
                rejectedSamples.add(new RejectedSampleRow(
                    order.getId(),
                    ot.getId(),
                    order.getLabOrderNo(),
                    order.getEncounterType(),
                    patientName,
                    order.getPmrn(),
                    visitRef,
                    wardBed,
                    ot.getTestNameSnapshot(),
                    sName,
                    ot.getSampleBarcode(),
                    status,
                    isRejectedNow,
                    ot.getSampleRejectionReason(),
                    ot.getSampleRejectedAt(),
                    ot.getSampleRejectedBy(),
                    redraws
                ));
            }

            if (isOutsourced) {
                outsourcedTests.add(new OutsourcedTestRow(
                    order.getId(),
                    ot.getId(),
                    order.getLabOrderNo(),
                    order.getEncounterType(),
                    patientName,
                    order.getPmrn(),
                    visitRef,
                    ot.getTestNameSnapshot(),
                    deptName,
                    ot.getSampleBarcode(),
                    status,
                    order.getOrderDateTime(),
                    expectedTat,
                    elapsedHours,
                    isOverdueActive
                ));
            }
        }

        List<DashboardOrderRow> orderRows = orderMap.values().stream()
            .map(OrderAcc::toRow)
            .toList();

        long opOrders = orderRows.stream().filter(o -> "OP".equalsIgnoreCase(o.encounterType())).count();
        long ipOrders = orderRows.stream().filter(o -> "IP".equalsIgnoreCase(o.encounterType())).count();
        long statOrders = orderRows.stream().filter(o -> "STAT".equalsIgnoreCase(o.priority())).count();

        TatBreakdown tatBreakdown = new TatBreakdown(
            orderToCollectCount > 0 ? round1((double) orderToCollectSumMin / orderToCollectCount) : 0.0,
            collectToEnterCount > 0 ? round1((double) collectToEnterSumMin / collectToEnterCount) : 0.0,
            enterToVerifyCount > 0 ? round1((double) enterToVerifySumMin / enterToVerifyCount) : 0.0,
            verifiedWithTatCount > 0 ? round1(((double) totalTatSumMin / verifiedWithTatCount) / 60.0) : 0.0,
            verifiedWithTatCount > 0 ? round1(((double) withinSlaCount * 100.0) / verifiedWithTatCount) : 100.0,
            verifiedWithTatCount,
            withinSlaCount,
            overdueVerifiedCount
        );

        List<DepartmentMatrixRow> deptMatrix = deptMap.values().stream()
            .sorted(Comparator.comparingLong(DeptAcc::total).reversed().thenComparing(d -> d.name))
            .map(DeptAcc::toRow)
            .toList();

        List<SampleTypeRow> sampleRows = sampleMap.values().stream()
            .sorted(Comparator.comparingLong(SampleAcc::total).reversed().thenComparing(s -> s.sampleName))
            .map(SampleAcc::toRow)
            .toList();

        List<HourlyLoadRow> hourlyLoad = new ArrayList<>(24);
        for (int h = 0; h < 24; h++) {
            hourlyLoad.add(new HourlyLoadRow(
                h,
                String.format("%02d:00", h),
                hourOrderIds[h].size(),
                hourTests[h],
                hourStatOrderIds[h].size()
            ));
        }

        urgentQueue.sort(Comparator
            .comparing((UrgentTestRow u) -> "STAT".equalsIgnoreCase(u.priority()) ? 0 : 1)
            .thenComparing(UrgentTestRow::overdue, Comparator.reverseOrder())
            .thenComparing(UrgentTestRow::elapsedHours, Comparator.reverseOrder()));

        criticalAlerts.sort(Comparator
            .comparing((CriticalAlertRow c) -> trimToNull(c.criticalNotifiedTo()) == null ? 0 : 1)
            .thenComparing(CriticalAlertRow::labOrderNo, Comparator.reverseOrder()));

        return new LabDashboardResponse(
            effFrom,
            effTo,
            normEncounter,
            normDept,
            normSample,
            List.copyOf(availableDepts),
            List.copyOf(availableSamples),
            orderRows.size(),
            opOrders,
            ipOrders,
            filteredTests.size(),
            pendingCollectionCount,
            collectedInLabCount,
            pendingVerifyCount,
            verifiedCount,
            statOrders,
            statPendingTests,
            overdueTatCount,
            criticalAlertsCount,
            criticalUnnotifiedCount,
            rejectedSamplesCount,
            totalRedrawsCount,
            outsourcedCount,
            outsourcedPendingCount,
            tatBreakdown,
            deptMatrix,
            sampleRows,
            hourlyLoad,
            orderRows,
            urgentQueue,
            criticalAlerts,
            rejectedSamples,
            outsourcedTests
        );
    }

    private Map<Long, List<LabResultValue>> loadCriticalValuesMap(List<LabOrderTest> tests) {
        if (tests.isEmpty()) return Map.of();
        List<Long> ids = tests.stream().map(LabOrderTest::getId).toList();
        Map<Long, List<LabResultValue>> map = new HashMap<>();
        int chunkSize = 500;
        for (int i = 0; i < ids.size(); i += chunkSize) {
            List<Long> sub = ids.subList(i, Math.min(i + chunkSize, ids.size()));
            for (LabResultValue rv : resultValueRepository.findCriticalValuesForOrderTests(sub)) {
                map.computeIfAbsent(rv.getLabOrderTest().getId(), k -> new ArrayList<>()).add(rv);
            }
        }
        return map;
    }

    private static String formatPatientName(Patient p) {
        if (p == null) return "-";
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    private static String normalizeEncounter(String enc) {
        if (enc == null || enc.isBlank() || "ALL".equalsIgnoreCase(enc.trim())) return null;
        String upper = enc.trim().toUpperCase();
        return ("OP".equals(upper) || "IP".equals(upper)) ? upper : null;
    }

    private static String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    private static String safeStr(String val) {
        return val != null ? val.trim() : "";
    }

    private static String safeUpper(String val, String fallback) {
        if (val == null || val.isBlank()) return fallback;
        return val.trim().toUpperCase();
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static final class DeptAcc {
        final String name;
        long pending;
        long collected;
        long entered;
        long verified;
        long statPending;
        long overdueTat;
        long tatSumMin;
        long tatCount;

        DeptAcc(String name) {
            this.name = name;
        }

        void add(String status, boolean isStatPending, boolean isOverdue, Long verifiedTatMin) {
            switch (status) {
                case "PENDING" -> pending++;
                case "COLLECTED" -> collected++;
                case "ENTERED" -> entered++;
                case "VERIFIED" -> verified++;
                default -> pending++;
            }
            if (isStatPending) statPending++;
            if (isOverdue) overdueTat++;
            if (verifiedTatMin != null) {
                tatSumMin += verifiedTatMin;
                tatCount++;
            }
        }

        long total() {
            return pending + collected + entered + verified;
        }

        DepartmentMatrixRow toRow() {
            double avgHrs = tatCount > 0 ? round1(((double) tatSumMin / tatCount) / 60.0) : 0.0;
            return new DepartmentMatrixRow(
                name, pending, collected, entered, verified, statPending, overdueTat, avgHrs, total()
            );
        }
    }

    private static final class SampleAcc {
        final String sampleName;
        final String sampleCode;
        long pending;
        long redraw;
        long collected;
        long entered;
        long verified;

        SampleAcc(String sampleName, String sampleCode) {
            this.sampleName = sampleName;
            this.sampleCode = sampleCode;
        }

        void add(String status, boolean isRejectedNow) {
            switch (status) {
                case "PENDING" -> pending++;
                case "COLLECTED" -> collected++;
                case "ENTERED" -> entered++;
                case "VERIFIED" -> verified++;
                default -> pending++;
            }
            if (isRejectedNow) redraw++;
        }

        long total() {
            return pending + collected + entered + verified;
        }

        SampleTypeRow toRow() {
            return new SampleTypeRow(sampleName, sampleCode, pending, redraw, collected, entered, verified, total());
        }
    }

    private static final class OrderAcc {
        final LabOrder order;
        final List<String> testNames = new ArrayList<>();
        final Set<String> deptNames = new LinkedHashSet<>();
        final List<String> barcodes = new ArrayList<>();
        boolean hasPending;
        boolean hasCollected;
        boolean hasEntered;
        boolean hasVerified;
        boolean hasOverdue;
        boolean hasCritical;
        boolean hasRejected;
        boolean hasOutsourced;

        OrderAcc(LabOrder order) {
            this.order = order;
        }

        void addTest(LabOrderTest ot, boolean isOverdue, boolean isCritical, boolean isRejected, boolean isOutsourced) {
            testNames.add(ot.getTestNameSnapshot());
            if (ot.getDepartmentNameSnapshot() != null && !ot.getDepartmentNameSnapshot().isBlank()) {
                deptNames.add(ot.getDepartmentNameSnapshot().trim());
            }
            if (ot.getSampleBarcode() != null && !ot.getSampleBarcode().isBlank()) {
                barcodes.add(ot.getSampleBarcode());
            }
            String st = safeUpper(ot.getStatus(), "PENDING");
            switch (st) {
                case "PENDING" -> hasPending = true;
                case "COLLECTED" -> hasCollected = true;
                case "ENTERED" -> hasEntered = true;
                case "VERIFIED" -> hasVerified = true;
                default -> hasPending = true;
            }
            if (isOverdue) hasOverdue = true;
            if (isCritical) hasCritical = true;
            if (isRejected) hasRejected = true;
            if (isOutsourced) hasOutsourced = true;
        }

        DashboardOrderRow toRow() {
            String visitRef = "IP".equalsIgnoreCase(order.getEncounterType())
                ? (order.getIpid() != null ? order.getIpid() : "-")
                : (order.getOpid() != null ? order.getOpid() : "-");
            String wardBed = "IP".equalsIgnoreCase(order.getEncounterType())
                ? Stream.of(order.getWardName(), order.getBedNumber()).filter(Objects::nonNull).filter(s -> !s.isBlank()).collect(Collectors.joining(" / "))
                : "-";
            if (wardBed.isBlank()) wardBed = "-";
            return new DashboardOrderRow(
                order.getId(),
                order.getLabOrderNo(),
                order.getEncounterType(),
                formatPatientName(order.getPatient()),
                order.getPmrn(),
                visitRef,
                wardBed,
                order.getOrderingDoctor(),
                order.getOrderDateTime(),
                order.getPriority(),
                order.getStatus(),
                testNames.size(),
                String.join(", ", testNames),
                String.join(", ", deptNames),
                String.join(", ", barcodes),
                hasPending,
                hasCollected,
                hasEntered,
                hasVerified,
                hasOverdue,
                hasCritical,
                hasRejected,
                hasOutsourced
            );
        }
    }
}
