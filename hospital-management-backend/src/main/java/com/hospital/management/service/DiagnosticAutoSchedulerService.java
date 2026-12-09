package com.hospital.management.service;

import com.hospital.management.dto.BulkInvestigationGenerateRequest;
import com.hospital.management.dto.BulkInvestigationGenerateResponse;
import com.hospital.management.dto.BulkInvestigationSummaryResponse;
import com.hospital.management.dto.BulkInvestigationSummaryResponse.EncounterCandidate;
import com.hospital.management.dto.BulkRadiologyDtos;
import com.hospital.management.dto.DiagnosticAutoDtos.*;
import com.hospital.management.entity.DiagnosticAutoRunLog;
import com.hospital.management.entity.DiagnosticAutoSchedule;
import com.hospital.management.entity.DiagnosticAutoScheduleItem;
import com.hospital.management.repository.DiagnosticAutoRunLogRepository;
import com.hospital.management.repository.DiagnosticAutoScheduleRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class DiagnosticAutoSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(DiagnosticAutoSchedulerService.class);
    private static final Set<String> VALID_DAYS = Arrays.stream(DayOfWeek.values())
        .map(DayOfWeek::name)
        .collect(Collectors.toSet());

    public record ItemTodayCount(long actualMale, long actualFemale, long systemMale, long systemFemale) {
        public static final ItemTodayCount ZERO = new ItemTodayCount(0L, 0L, 0L, 0L);

        public long actualTotal() {
            return actualMale + actualFemale;
        }

        public long systemTotal() {
            return systemMale + systemFemale;
        }

        public long maleTotal() {
            return actualMale + systemMale;
        }

        public long femaleTotal() {
            return actualFemale + systemFemale;
        }

        public long totalCount() {
            return actualTotal() + systemTotal();
        }
    }

    private static final class MutableItemAllocation {
        final DiagnosticAutoScheduleItem item;
        final ItemTodayCount todayCount;
        final int pacedGap;
        final int dailyTarget;
        final int availMale;
        final int availFemale;
        int allocUnits;

        MutableItemAllocation(
            DiagnosticAutoScheduleItem item,
            ItemTodayCount todayCount,
            int pacedGap,
            int availMale,
            int availFemale
        ) {
            this.item = item;
            this.todayCount = todayCount;
            this.pacedGap = pacedGap;
            this.dailyTarget = item.totalTarget();
            this.availMale = availMale;
            this.availFemale = availFemale;
        }
    }

    private final DiagnosticAutoScheduleRepository scheduleRepository;
    private final DiagnosticAutoRunLogRepository runLogRepository;
    private final BulkInvestigationService bulkInvestigationService;
    private final BulkRadiologyService bulkRadiologyService;
    private LabOrderTestRepository labOrderTestRepository;
    private RadiologyOrderItemRepository radiologyOrderItemRepository;

    public DiagnosticAutoSchedulerService(
        DiagnosticAutoScheduleRepository scheduleRepository,
        DiagnosticAutoRunLogRepository runLogRepository,
        BulkInvestigationService bulkInvestigationService,
        BulkRadiologyService bulkRadiologyService
    ) {
        this.scheduleRepository = scheduleRepository;
        this.runLogRepository = runLogRepository;
        this.bulkInvestigationService = bulkInvestigationService;
        this.bulkRadiologyService = bulkRadiologyService;
    }

    @Autowired(required = false)
    public void setLabOrderTestRepository(LabOrderTestRepository labOrderTestRepository) {
        this.labOrderTestRepository = labOrderTestRepository;
    }

    @Autowired(required = false)
    public void setRadiologyOrderItemRepository(RadiologyOrderItemRepository radiologyOrderItemRepository) {
        this.radiologyOrderItemRepository = radiologyOrderItemRepository;
    }

    @Transactional(readOnly = true)
    public List<DiagnosticAutoScheduleResponse> listSchedules(String diagnosticType, String encounterType) {
        String dt = trimToNull(diagnosticType);
        String et = trimToNull(encounterType);
        return scheduleRepository.findAllByOrderByIdDesc().stream()
            .filter(s -> dt == null || dt.equalsIgnoreCase(s.getDiagnosticType()))
            .filter(s -> et == null || et.equalsIgnoreCase(s.getEncounterType()))
            .map(DiagnosticAutoScheduleResponse::from)
            .toList();
    }

    @Transactional
    public DiagnosticAutoScheduleResponse createSchedule(DiagnosticAutoScheduleRequest r) {
        DiagnosticAutoSchedule s = new DiagnosticAutoSchedule();
        applyRequest(s, r);
        return DiagnosticAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public DiagnosticAutoScheduleResponse updateSchedule(Long id, DiagnosticAutoScheduleRequest r) {
        DiagnosticAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diagnostic auto schedule not found"));
        applyRequest(s, r);
        return DiagnosticAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public DiagnosticAutoScheduleResponse toggleSchedule(Long id) {
        DiagnosticAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diagnostic auto schedule not found"));
        s.setEnabled(!s.isEnabled());
        return DiagnosticAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public void deleteSchedule(Long id) {
        if (!scheduleRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Diagnostic auto schedule not found");
        }
        scheduleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<DiagnosticAutoRunLogResponse> listLogs(Long scheduleId, int limit) {
        int safeLimit = Math.min(Math.max(1, limit), 100);
        List<DiagnosticAutoRunLog> logs = scheduleId != null
            ? runLogRepository.findByScheduleIdOrderByRunAtDescIdDesc(scheduleId, PageRequest.of(0, safeLimit))
            : runLogRepository.findAllByOrderByRunAtDescIdDesc(PageRequest.of(0, safeLimit));
        return logs.stream().map(DiagnosticAutoRunLogResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ScheduleProgressResponse getTodayProgress(Long scheduleId) {
        DiagnosticAutoSchedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diagnostic auto schedule not found"));
        LocalDate today = LocalDate.now();
        Map<Long, ItemTodayCount> counts = loadTodayItemCounts(
            schedule.getDiagnosticType(),
            schedule.getEncounterType(),
            today
        );

        int totalDailyTarget = 0;
        long totalActual = 0L;
        long totalSystem = 0L;
        long totalRemaining = 0L;
        List<InvestigationProgressDto> rows = new ArrayList<>();

        if (schedule.getItems() != null) {
            for (DiagnosticAutoScheduleItem item : schedule.getItems()) {
                int target = item.totalTarget();
                if (target <= 0) continue;
                ItemTodayCount c = counts.getOrDefault(item.getItemId(), ItemTodayCount.ZERO);
                long totalToday = c.totalCount();
                long remaining = Math.max(0L, target - totalToday);
                totalDailyTarget += target;
                totalActual += c.actualTotal();
                totalSystem += c.systemTotal();
                totalRemaining += remaining;
                rows.add(new InvestigationProgressDto(
                    item.getItemId(),
                    item.getItemName(),
                    target,
                    item.getMaleTarget(),
                    item.getFemaleTarget(),
                    c.actualTotal(),
                    c.systemTotal(),
                    totalToday,
                    remaining
                ));
            }
        }

        return new ScheduleProgressResponse(
            schedule.getId(),
            schedule.getName(),
            schedule.getDiagnosticType(),
            schedule.getEncounterType(),
            today,
            totalDailyTarget,
            totalActual,
            totalSystem,
            totalActual + totalSystem,
            totalRemaining,
            rows
        );
    }

    @Scheduled(fixedDelay = 60000L)
    public synchronized void runScheduledTick() {
        executeDueSchedules(LocalDateTime.now());
    }

    @Transactional
    public synchronized void executeDueSchedules(LocalDateTime now) {
        for (DiagnosticAutoSchedule schedule : scheduleRepository.findByEnabledTrueOrderByIdAsc()) {
            if (!isDueForAutoRun(schedule, now)) continue;
            try {
                executeScheduleInternal(schedule, now, false);
            } catch (Exception ex) {
                log.warn("Diagnostic auto schedule {} failed: {}", schedule.getId(), ex.getMessage());
            }
        }
    }

    @Transactional
    public synchronized DiagnosticAutoRunLogResponse runScheduleNow(Long scheduleId) {
        DiagnosticAutoSchedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diagnostic auto schedule not found"));
        return DiagnosticAutoRunLogResponse.from(executeScheduleInternal(schedule, LocalDateTime.now(), true));
    }

    DiagnosticAutoRunLog executeScheduleInternal(DiagnosticAutoSchedule schedule, LocalDateTime now, boolean manualTrigger) {
        String triggerType = manualTrigger ? "MANUAL" : "AUTO";
        LocalDate today = now.toLocalDate();
        LocalDate fromDate = "IP".equalsIgnoreCase(schedule.getEncounterType()) ? today.minusDays(7) : today;
        LocalDate toDate = today;

        try {
            double fraction = computeElapsedFraction(
                schedule.getStartTime(), schedule.getEndTime(), now.toLocalTime(), schedule.getIntervalMinutes(), manualTrigger
            );
            int runCap = resolveRunCap(schedule, fraction);

            boolean hasCountMatrix = schedule.getItems() != null
                && schedule.getItems().stream().anyMatch(it -> it.totalTarget() > 0);

            if (hasCountMatrix) {
                return executeCountMatrixSchedule(schedule, now, today, fromDate, toDate, triggerType, fraction, runCap);
            }

            List<Long> itemPool = parseItemIds(schedule.getItemIdsCsv());
            if (itemPool.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No tests or studies configured on schedule");
            }

            List<EncounterCandidate> candidates = loadCandidates(schedule, fromDate, toDate);
            int totalEligible = candidates.size();
            long alreadyCovered = candidates.stream().filter(EncounterCandidate::hasExistingLabOrder).count();
            int coveragePct = schedule.getTargetCoveragePercent() != null ? schedule.getTargetCoveragePercent() : 60;

            int targetTotal = (int) Math.ceil(totalEligible * (coveragePct / 100.0));
            long expectedByNow = Math.round(targetTotal * fraction);
            int remainingOverall = Math.max(0, targetTotal - (int) alreadyCovered);
            int pacedGap = Math.max(0, (int) (expectedByNow - alreadyCovered));
            int toCreate = Math.min(runCap, Math.min(remainingOverall, pacedGap));

            List<EncounterCandidate> pendingPool = new ArrayList<>(
                candidates.stream()
                    .filter(c -> !schedule.isSkipExisting() || !c.hasExistingLabOrder())
                    .toList()
            );
            Collections.shuffle(pendingPool, ThreadLocalRandom.current());
            List<EncounterCandidate> chosen = pendingPool.stream().limit(toCreate).toList();

            schedule.setLastRunAt(now);
            scheduleRepository.save(schedule);

            if (chosen.isEmpty()) {
                DiagnosticAutoRunLog skipped = buildLog(schedule, now, triggerType, 0, 0, "SKIPPED");
                skipped.setSummaryText(String.format(
                    "%s %s coverage satisfied (%d/%d covered, target %d%%, pace %d%%)",
                    schedule.getDiagnosticType(), schedule.getEncounterType(),
                    alreadyCovered, totalEligible, coveragePct, Math.round(fraction * 100)
                ));
                return runLogRepository.save(skipped);
            }

            int ordersCreated = 0;
            int itemsReported = 0;
            boolean randomSubset = "RANDOM_SUBSET".equalsIgnoreCase(schedule.getPickMode());

            if (!randomSubset) {
                List<Long> encIds = chosen.stream().map(EncounterCandidate::encounterId).toList();
                int[] counts = generateBatch(schedule, encIds, itemPool, now);
                ordersCreated += counts[0];
                itemsReported += counts[1];
            } else {
                for (EncounterCandidate c : chosen) {
                    List<Long> subIds = pickRandomSubset(
                        itemPool,
                        schedule.getMinItemsPerOrder() != null ? schedule.getMinItemsPerOrder() : 1,
                        schedule.getMaxItemsPerOrder() != null ? schedule.getMaxItemsPerOrder() : 3
                    );
                    int[] counts = generateBatch(schedule, List.of(c.encounterId()), subIds, now);
                    ordersCreated += counts[0];
                    itemsReported += counts[1];
                }
            }

            DiagnosticAutoRunLog ok = buildLog(schedule, now, triggerType, ordersCreated, itemsReported, "SUCCESS");
            ok.setSummaryText(String.format(
                "%s %s: +%d order(s), %d test/study item(s) (target %d%%, pace %d%%)",
                schedule.getDiagnosticType(), schedule.getEncounterType(),
                ordersCreated, itemsReported, coveragePct, Math.round(fraction * 100)
            ));
            return runLogRepository.save(ok);
        } catch (Exception ex) {
            schedule.setLastRunAt(now);
            scheduleRepository.save(schedule);

            DiagnosticAutoRunLog failed = buildLog(schedule, now, triggerType, 0, 0, "FAILED");
            failed.setSummaryText("Diagnostic auto-run failed");
            failed.setErrorMessage(trimToMax(ex.getMessage(), 950));
            return runLogRepository.save(failed);
        }
    }

    private DiagnosticAutoRunLog executeCountMatrixSchedule(
        DiagnosticAutoSchedule schedule,
        LocalDateTime now,
        LocalDate today,
        LocalDate fromDate,
        LocalDate toDate,
        String triggerType,
        double fraction,
        int runCap
    ) {
        Map<Long, ItemTodayCount> todayCounts = loadTodayItemCounts(
            schedule.getDiagnosticType(),
            schedule.getEncounterType(),
            today
        );
        List<EncounterCandidate> candidates = loadCandidates(schedule, fromDate, toDate);
        Random rng = ThreadLocalRandom.current();

        List<EncounterCandidate> malePool = new ArrayList<>();
        List<EncounterCandidate> femalePool = new ArrayList<>();
        for (EncounterCandidate c : candidates) {
            if (schedule.isSkipExisting() && c.hasExistingLabOrder()) {
                continue;
            }
            if ("Female".equalsIgnoreCase(c.gender())) {
                femalePool.add(c);
            } else {
                malePool.add(c);
            }
        }
        Collections.shuffle(malePool, rng);
        Collections.shuffle(femalePool, rng);

        List<MutableItemAllocation> pending = new ArrayList<>();
        for (DiagnosticAutoScheduleItem item : schedule.getItems()) {
            int dailyTarget = item.totalTarget();
            if (dailyTarget <= 0) continue;
            ItemTodayCount tc = todayCounts.getOrDefault(item.getItemId(), ItemTodayCount.ZERO);
            int availMale = malePool.isEmpty() ? 0 : Math.max(0, item.getMaleTarget() - (int) tc.maleTotal());
            int availFemale = femalePool.isEmpty() ? 0 : Math.max(0, item.getFemaleTarget() - (int) tc.femaleTotal());
            if (!schedule.isSkipExisting()) {
                availMale = Math.min(availMale, malePool.size());
                availFemale = Math.min(availFemale, femalePool.size());
            }
            int maxRemainingOverall = availMale + availFemale;
            if (maxRemainingOverall <= 0) continue;

            long expectedByNow = Math.round(dailyTarget * fraction);
            int satisfied = Math.min(item.getMaleTarget(), (int) tc.maleTotal())
                + Math.min(item.getFemaleTarget(), (int) tc.femaleTotal());
            int pacedGap = Math.max(0, (int) (expectedByNow - satisfied));
            int effectiveGap = Math.min(maxRemainingOverall, pacedGap);
            if (effectiveGap > 0) {
                pending.add(new MutableItemAllocation(item, tc, effectiveGap, availMale, availFemale));
            }
        }

        int effectiveCap = schedule.isSkipExisting()
            ? Math.min(runCap, malePool.size() + femalePool.size())
            : runCap;
        List<MutableItemAllocation> chosen = allocateAcrossItems(
            pending,
            effectiveCap,
            schedule.isSpreadAcrossItems()
        );

        schedule.setLastRunAt(now);
        scheduleRepository.save(schedule);

        if (chosen.isEmpty()) {
            DiagnosticAutoRunLog skipped = buildLog(schedule, now, triggerType, 0, 0, "SKIPPED");
            skipped.setSummaryText(
                malePool.isEmpty() && femalePool.isEmpty()
                    ? String.format("%s %s: no eligible patients pending (pace=%d%%).", schedule.getDiagnosticType(), schedule.getEncounterType(), Math.round(fraction * 100))
                    : String.format("Target pace already satisfied by today's %s %s orders (pace=%d%%).", schedule.getDiagnosticType(), schedule.getEncounterType(), Math.round(fraction * 100))
            );
            return runLogRepository.save(skipped);
        }

        int ordersCreated = 0;
        int itemsReported = 0;
        int maleCursor = 0;
        int femaleCursor = 0;
        List<String> itemSummaries = new ArrayList<>();

        for (MutableItemAllocation d : chosen) {
            if (d.allocUnits <= 0) continue;
            int[] genderCounts = splitByGender(d.allocUnits, d.availMale, d.availFemale);
            int reqMale = genderCounts[0];
            int reqFemale = genderCounts[1];

            if (schedule.isSkipExisting()) {
                int remMale = Math.max(0, malePool.size() - maleCursor);
                int remFemale = Math.max(0, femalePool.size() - femaleCursor);
                if (reqMale > remMale) {
                    int deficit = reqMale - remMale;
                    reqMale = remMale;
                    int shiftFemale = Math.min(deficit, Math.min(Math.max(0, d.availFemale - reqFemale), remFemale - reqFemale));
                    reqFemale += Math.max(0, shiftFemale);
                }
                if (reqFemale > remFemale) {
                    int deficit = reqFemale - remFemale;
                    reqFemale = remFemale;
                    int shiftMale = Math.min(deficit, Math.min(Math.max(0, d.availMale - reqMale), remMale - reqMale));
                    reqMale += Math.max(0, shiftMale);
                }
            } else {
                reqMale = Math.min(reqMale, malePool.size());
                reqFemale = Math.min(reqFemale, femalePool.size());
            }

            List<Long> encIds = new ArrayList<>(reqMale + reqFemale);
            for (int i = 0; i < reqMale; i++) {
                EncounterCandidate c = malePool.get(maleCursor % malePool.size());
                maleCursor++;
                encIds.add(c.encounterId());
            }
            for (int i = 0; i < reqFemale; i++) {
                EncounterCandidate c = femalePool.get(femaleCursor % femalePool.size());
                femaleCursor++;
                encIds.add(c.encounterId());
            }
            if (encIds.isEmpty()) continue;

            Collections.shuffle(encIds, rng);
            int[] counts = generateBatch(schedule, encIds, List.of(d.item.getItemId()), now);
            ordersCreated += counts[0];
            itemsReported += counts[1];
            itemSummaries.add(d.item.getItemName() + ":+" + encIds.size());
        }

        if (itemSummaries.isEmpty()) {
            DiagnosticAutoRunLog skipped = buildLog(schedule, now, triggerType, 0, 0, "SKIPPED");
            skipped.setSummaryText(String.format(
                "%s %s: no eligible Male/Female encounters available (pace=%d%%).",
                schedule.getDiagnosticType(), schedule.getEncounterType(), Math.round(fraction * 100)
            ));
            return runLogRepository.save(skipped);
        }

        DiagnosticAutoRunLog ok = buildLog(schedule, now, triggerType, ordersCreated, itemsReported, "SUCCESS");
        ok.setSummaryText(String.format(
            "%s %s: %s (pace=%d%%)",
            schedule.getDiagnosticType(), schedule.getEncounterType(),
            String.join(", ", itemSummaries), Math.round(fraction * 100)
        ));
        return runLogRepository.save(ok);
    }

    private List<EncounterCandidate> loadCandidates(DiagnosticAutoSchedule schedule, LocalDate fromDate, LocalDate toDate) {
        if ("RADIOLOGY".equalsIgnoreCase(schedule.getDiagnosticType())) {
            BulkRadiologyDtos.SummaryResponse summary = bulkRadiologyService.getSummary(
                schedule.getEncounterType(), schedule.getSourceFilter(), fromDate, toDate, null, null
            );
            return summary.encounters();
        }
        BulkInvestigationSummaryResponse summary = bulkInvestigationService.getSummary(
            schedule.getEncounterType(), schedule.getSourceFilter(), fromDate, toDate, null, null
        );
        return summary.encounters();
    }

    private DiagnosticAutoRunLog buildLog(
        DiagnosticAutoSchedule schedule,
        LocalDateTime now,
        String triggerType,
        int ordersCreated,
        int itemsReported,
        String status
    ) {
        DiagnosticAutoRunLog row = new DiagnosticAutoRunLog();
        row.setScheduleId(schedule.getId());
        row.setScheduleName(schedule.getName());
        row.setDiagnosticType(schedule.getDiagnosticType());
        row.setEncounterType(schedule.getEncounterType());
        row.setRunAt(now);
        row.setTriggerType(triggerType);
        row.setOrdersCreated(ordersCreated);
        row.setItemsReported(itemsReported);
        row.setStatus(status);
        return row;
    }

    int resolveRunCap(DiagnosticAutoSchedule schedule, double fraction) {
        int maxPerRun = schedule.getMaxOrdersPerRun() != null && schedule.getMaxOrdersPerRun() > 0
            ? schedule.getMaxOrdersPerRun()
            : 15;
        int minPerRun = schedule.getMinOrdersPerRun() != null && schedule.getMinOrdersPerRun() > 0
            ? Math.min(maxPerRun, schedule.getMinOrdersPerRun())
            : Math.max(1, (int) Math.round(maxPerRun * 0.6));
        if (fraction >= 1.0 || minPerRun >= maxPerRun) {
            return maxPerRun;
        }
        return ThreadLocalRandom.current().nextInt(minPerRun, maxPerRun + 1);
    }

    private List<MutableItemAllocation> allocateAcrossItems(
        List<MutableItemAllocation> pending,
        int runCap,
        boolean spreadAcrossItems
    ) {
        if (pending.isEmpty() || runCap <= 0) {
            return List.of();
        }
        if (!spreadAcrossItems) {
            int remainingCap = runCap;
            List<MutableItemAllocation> seq = new ArrayList<>();
            for (MutableItemAllocation d : pending) {
                if (remainingCap <= 0) break;
                d.allocUnits = Math.min(d.pacedGap, remainingCap);
                remainingCap -= d.allocUnits;
                if (d.allocUnits > 0) seq.add(d);
            }
            return seq;
        }

        Random rng = ThreadLocalRandom.current();
        List<MutableItemAllocation> sorted = new ArrayList<>(pending);
        sorted.sort(
            Comparator.comparingInt((MutableItemAllocation d) -> d.pacedGap).reversed()
                .thenComparing(Comparator.comparingInt((MutableItemAllocation d) -> d.dailyTarget).reversed())
                .thenComparing(d -> d.item.getItemName())
        );

        int totalPending = sorted.stream().mapToInt(d -> d.pacedGap).sum();
        if (totalPending <= runCap) {
            for (MutableItemAllocation d : sorted) {
                d.allocUnits = d.pacedGap;
            }
            Collections.shuffle(sorted, rng);
            return sorted;
        }

        double[] remWeights = new double[sorted.size()];
        int assigned = 0;
        for (int i = 0; i < sorted.size(); i++) {
            MutableItemAllocation d = sorted.get(i);
            double exact = ((double) d.pacedGap * runCap) / totalPending;
            int base = Math.min(d.pacedGap, (int) Math.floor(exact));
            d.allocUnits = base;
            assigned += base;
            remWeights[i] = d.allocUnits < d.pacedGap ? Math.max(0.0, exact - base) : 0.0;
        }

        int left = runCap - assigned;
        while (left > 0) {
            int pickedIdx = pickWeightedIndex(sorted, remWeights, rng);
            if (pickedIdx < 0) break;
            sorted.get(pickedIdx).allocUnits++;
            remWeights[pickedIdx] = 0.0;
            left--;
        }

        List<MutableItemAllocation> chosen = sorted.stream()
            .filter(d -> d.allocUnits > 0)
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(chosen, rng);
        return chosen;
    }

    private int pickWeightedIndex(List<MutableItemAllocation> sorted, double[] remWeights, Random rng) {
        double totalWeight = 0.0;
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).allocUnits < sorted.get(i).pacedGap && remWeights[i] > 0.0) {
                totalWeight += remWeights[i];
            }
        }
        if (totalWeight > 0.0) {
            double r = rng.nextDouble() * totalWeight;
            double acc = 0.0;
            int lastEligible = -1;
            for (int i = 0; i < sorted.size(); i++) {
                if (sorted.get(i).allocUnits < sorted.get(i).pacedGap && remWeights[i] > 0.0) {
                    lastEligible = i;
                    acc += remWeights[i];
                    if (r <= acc) {
                        return i;
                    }
                }
            }
            return lastEligible;
        }

        int fallbackGapTotal = 0;
        for (MutableItemAllocation d : sorted) {
            if (d.allocUnits < d.pacedGap) {
                fallbackGapTotal += (d.pacedGap - d.allocUnits);
            }
        }
        if (fallbackGapTotal <= 0) return -1;
        int r = rng.nextInt(fallbackGapTotal);
        int acc = 0;
        for (int i = 0; i < sorted.size(); i++) {
            MutableItemAllocation d = sorted.get(i);
            if (d.allocUnits < d.pacedGap) {
                acc += (d.pacedGap - d.allocUnits);
                if (r < acc) return i;
            }
        }
        return -1;
    }

    private int[] splitByGender(int units, int maleAvail, int femaleAvail) {
        if (units <= 0) return new int[]{0, 0};
        int totalAvail = maleAvail + femaleAvail;
        if (totalAvail <= 0) return new int[]{0, 0};
        if (units >= totalAvail) return new int[]{maleAvail, femaleAvail};
        int male = (int) Math.round(((double) maleAvail * units) / totalAvail);
        male = Math.max(0, Math.min(maleAvail, male));
        int female = units - male;
        if (female > femaleAvail) {
            female = femaleAvail;
            male = Math.min(maleAvail, units - female);
        }
        return new int[]{male, female};
    }

    private Map<Long, ItemTodayCount> loadTodayItemCounts(String diagnosticType, String encounterType, LocalDate date) {
        LocalDateTime fromDt = date.atStartOfDay();
        LocalDateTime toExclusive = fromDt.plusDays(1);
        List<Object[]> rows = List.of();
        if ("RADIOLOGY".equalsIgnoreCase(diagnosticType)) {
            if (radiologyOrderItemRepository != null) {
                rows = radiologyOrderItemRepository.countInRangeByStudyGenderAndSource(encounterType, fromDt, toExclusive);
            }
        } else {
            if (labOrderTestRepository != null) {
                rows = labOrderTestRepository.countInRangeByTestGenderAndSource(encounterType, fromDt, toExclusive);
            }
        }
        Map<Long, long[]> raw = new HashMap<>();
        for (Object[] row : rows) {
            if (row[0] == null) continue;
            Long itemId = ((Number) row[0]).longValue();
            String gender = row[1] != null ? row[1].toString() : "Male";
            String cSrc = row[2] != null ? row[2].toString() : null;
            String aSrc = row[3] != null ? row[3].toString() : null;
            String pSrc = row[4] != null ? row[4].toString() : null;
            String source = cSrc != null ? cSrc : (aSrc != null ? aSrc : (pSrc != null ? pSrc : "ACTUAL"));
            long count = ((Number) row[5]).longValue();
            long[] b = raw.computeIfAbsent(itemId, k -> new long[4]); // [actM, actF, sysM, sysF]
            boolean female = "Female".equalsIgnoreCase(gender);
            if ("SYSTEM".equalsIgnoreCase(source)) {
                b[female ? 3 : 2] += count;
            } else {
                b[female ? 1 : 0] += count;
            }
        }
        Map<Long, ItemTodayCount> out = new HashMap<>();
        for (Map.Entry<Long, long[]> e : raw.entrySet()) {
            long[] b = e.getValue();
            out.put(e.getKey(), new ItemTodayCount(b[0], b[1], b[2], b[3]));
        }
        return out;
    }

    private int[] generateBatch(
        DiagnosticAutoSchedule schedule,
        List<Long> encounterIds,
        List<Long> itemIds,
        LocalDateTime now
    ) {
        if ("RADIOLOGY".equalsIgnoreCase(schedule.getDiagnosticType())) {
            BulkRadiologyDtos.GenerateResponse res = bulkRadiologyService.generate(
                new BulkRadiologyDtos.GenerateRequest(
                    schedule.getEncounterType(),
                    schedule.getSourceFilter(),
                    null,
                    null,
                    null,
                    null,
                    encounterIds,
                    itemIds,
                    encounterIds.size(),
                    schedule.isSkipExisting(),
                    "Auto-Scheduled Diagnostic Evaluation",
                    schedule.getEnteredOrPerformedBy(),
                    schedule.getVerifiedBy(),
                    schedule.getVerifiedBy(),
                    now
                )
            );
            return new int[]{res.ordersCreated(), res.studiesReported()};
        }
        BulkInvestigationGenerateResponse res = bulkInvestigationService.generate(
            new BulkInvestigationGenerateRequest(
                schedule.getEncounterType(),
                itemIds,
                encounterIds,
                encounterIds.size(),
                schedule.getSourceFilter(),
                null,
                null,
                null,
                null,
                schedule.isSkipExisting(),
                schedule.getEnteredOrPerformedBy(),
                schedule.getVerifiedBy(),
                now
            )
        );
        return new int[]{res.ordersVerified(), res.testsReported()};
    }

    private List<Long> pickRandomSubset(List<Long> pool, int minItems, int maxItems) {
        List<Long> copy = new ArrayList<>(pool);
        Collections.shuffle(copy, ThreadLocalRandom.current());
        int lo = Math.max(1, Math.min(minItems, copy.size()));
        int hi = Math.max(lo, Math.min(maxItems, copy.size()));
        int count = lo == hi ? lo : ThreadLocalRandom.current().nextInt(lo, hi + 1);
        return copy.subList(0, count);
    }

    boolean isDueForAutoRun(DiagnosticAutoSchedule schedule, LocalDateTime now) {
        if (!schedule.isEnabled()) return false;
        Set<String> allowedDays = parseActiveDays(schedule.getActiveDays());
        if (!allowedDays.contains(now.getDayOfWeek().name())) return false;
        LocalTime t = now.toLocalTime();
        if (t.isBefore(schedule.getStartTime()) || t.isAfter(schedule.getEndTime())) return false;
        if (schedule.getLastRunAt() != null && schedule.getLastRunAt().toLocalDate().equals(now.toLocalDate())) {
            long minsSinceLast = Duration.between(schedule.getLastRunAt(), now).toMinutes();
            int interval = schedule.getIntervalMinutes() != null ? schedule.getIntervalMinutes() : 20;
            if (minsSinceLast < interval) return false;
        }
        return true;
    }

    private double computeElapsedFraction(
        LocalTime startTime,
        LocalTime endTime,
        LocalTime currentTime,
        Integer intervalMinutes,
        boolean manualTrigger
    ) {
        long windowSeconds = Duration.between(startTime, endTime).getSeconds();
        if (windowSeconds <= 0) return 1.0;
        int intervalSec = (intervalMinutes != null && intervalMinutes > 0 ? intervalMinutes : 20) * 60;
        if (!currentTime.isBefore(endTime)) return 1.0;
        if (currentTime.isBefore(startTime)) {
            return manualTrigger ? Math.min(1.0, Math.max(0.15, (double) intervalSec / windowSeconds)) : 0.0;
        }
        long elapsedSeconds = Duration.between(startTime, currentTime).getSeconds();
        if (windowSeconds - elapsedSeconds <= intervalSec) return 1.0;
        return Math.min(1.0, Math.max(0.0, (double) elapsedSeconds / windowSeconds));
    }

    private void applyRequest(DiagnosticAutoSchedule s, DiagnosticAutoScheduleRequest r) {
        if (!r.endTime().isAfter(r.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (r.minOrdersPerRun() != null && r.minOrdersPerRun() > r.maxOrdersPerRun()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Minimum orders per run cannot exceed maximum orders per run"
            );
        }
        String diagType = r.diagnosticType().trim().toUpperCase(Locale.ROOT);
        if (!"LAB".equals(diagType) && !"RADIOLOGY".equals(diagType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "diagnosticType must be LAB or RADIOLOGY");
        }
        String encType = r.encounterType().trim().toUpperCase(Locale.ROOT);
        if (!"OP".equals(encType) && !"IP".equals(encType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "encounterType must be OP or IP");
        }
        String src = trimToNull(r.sourceFilter()) != null ? r.sourceFilter().trim().toUpperCase(Locale.ROOT) : "SYSTEM";
        if (!Set.of("SYSTEM", "ACTUAL", "ALL").contains(src)) {
            src = "SYSTEM";
        }
        Set<String> days = new LinkedHashSet<>();
        for (String d : r.activeDays()) {
            String up = d == null ? "" : d.trim().toUpperCase(Locale.ROOT);
            if (!VALID_DAYS.contains(up)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid active day: " + d);
            }
            days.add(up);
        }

        List<DiagnosticAutoScheduleItem> nextItems = new ArrayList<>();
        Set<Long> seenIds = new LinkedHashSet<>();
        Set<String> seenNames = new HashSet<>();
        if (r.items() != null) {
            for (ItemTargetRequest itemReq : r.items()) {
                if (itemReq == null || itemReq.itemId() == null || itemReq.totalTarget() <= 0) continue;
                if (!seenIds.add(itemReq.itemId())) continue;
                String cleanName = trimToNull(itemReq.itemName()) != null
                    ? itemReq.itemName().trim()
                    : ("Item #" + itemReq.itemId());
                if (!seenNames.add(cleanName.toLowerCase(Locale.ROOT))) continue;

                DiagnosticAutoScheduleItem item = new DiagnosticAutoScheduleItem();
                item.setSchedule(s);
                item.setItemId(itemReq.itemId());
                item.setItemName(cleanName);
                item.setMaleTarget(Math.max(0, Math.min(500, itemReq.maleTarget())));
                item.setFemaleTarget(Math.max(0, Math.min(500, itemReq.femaleTarget())));
                nextItems.add(item);
            }
        }

        List<Long> legacyIds = r.itemIds() != null
            ? r.itemIds().stream().filter(Objects::nonNull).distinct().toList()
            : List.of();
        if (nextItems.isEmpty() && legacyIds.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Configure a positive Male or Female count for at least one investigation"
            );
        }

        int minItems = r.minItemsPerOrder() != null ? r.minItemsPerOrder() : 1;
        int maxItems = r.maxItemsPerOrder() != null ? Math.max(minItems, r.maxItemsPerOrder()) : Math.max(minItems, 3);
        List<Long> effectiveIds = !nextItems.isEmpty()
            ? nextItems.stream().map(DiagnosticAutoScheduleItem::getItemId).toList()
            : legacyIds;

        s.setName(r.name().trim());
        s.setDiagnosticType(diagType);
        s.setEncounterType(encType);
        s.setSourceFilter(src);
        s.setStartTime(r.startTime());
        s.setEndTime(r.endTime());
        s.setIntervalMinutes(r.intervalMinutes());
        s.setActiveDays(String.join(",", days));
        s.setTargetCoveragePercent(r.targetCoveragePercent() != null ? r.targetCoveragePercent() : 100);
        s.setMinOrdersPerRun(
            r.minOrdersPerRun() != null
                ? r.minOrdersPerRun()
                : Math.max(1, (int) Math.round(r.maxOrdersPerRun() * 0.6))
        );
        s.setMaxOrdersPerRun(r.maxOrdersPerRun());
        s.setSpreadAcrossItems(r.spreadAcrossItems() == null || r.spreadAcrossItems());
        s.setPickMode(!nextItems.isEmpty()
            ? "COUNT_MATRIX"
            : (trimToNull(r.pickMode()) != null ? r.pickMode().trim().toUpperCase(Locale.ROOT) : "RANDOM_SUBSET"));
        s.setMinItemsPerOrder(minItems);
        s.setMaxItemsPerOrder(maxItems);
        s.setItemIdsCsv(effectiveIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        s.setSkipExisting(r.skipExisting() == null || r.skipExisting());
        s.setEnteredOrPerformedBy(trimToNull(r.enteredOrPerformedBy()));
        s.setVerifiedBy(trimToNull(r.verifiedBy()));
        s.setEnabled(r.enabled() == null || r.enabled());
        s.getItems().clear();
        s.getItems().addAll(nextItems);
    }

    private List<Long> parseItemIds(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(Long::parseLong)
            .distinct()
            .toList();
    }

    private Set<String> parseActiveDays(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .map(s -> s.toUpperCase(Locale.ROOT))
            .filter(VALID_DAYS::contains)
            .collect(Collectors.toSet());
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    private String trimToMax(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
