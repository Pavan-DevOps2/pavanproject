package com.hospital.management.service;

import com.hospital.management.dto.BulkAutoDtos.*;
import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.entity.BulkAutoRunLog;
import com.hospital.management.entity.BulkAutoSchedule;
import com.hospital.management.entity.BulkAutoScheduleItem;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.repository.BulkAutoRunLogRepository;
import com.hospital.management.repository.BulkAutoScheduleRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class BulkAutoSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(BulkAutoSchedulerService.class);
    private static final Set<String> VALID_DAYS = Arrays.stream(DayOfWeek.values())
        .map(DayOfWeek::name)
        .collect(Collectors.toSet());

    public record DeptTodayCount(long actualCount, long systemCount, long newCount, long oldCount) {
        public static final DeptTodayCount ZERO = new DeptTodayCount(0L, 0L, 0L, 0L);

        public long totalCount() {
            return actualCount + systemCount;
        }
    }

    private static final class MutableDeptAllocation {
        final BulkAutoScheduleItem item;
        final DeptTodayCount todayCount;
        final int pacedGap;
        final int dailyTarget;
        final int newTarget;
        final int oldTarget;
        final int availNew;
        final int availOld;
        int allocUnits;
        int newUnits;
        int oldUnits;

        MutableDeptAllocation(BulkAutoScheduleItem item, DeptTodayCount todayCount, int pacedGap) {
            this.item = item;
            this.todayCount = todayCount;
            this.pacedGap = pacedGap;
            this.dailyTarget = item.totalTarget();
            this.newTarget = item.getNewMaleTarget() + item.getNewFemaleTarget();
            this.oldTarget = item.getOldMaleTarget() + item.getOldFemaleTarget();
            this.availNew = Math.max(0, newTarget - (int) todayCount.newCount());
            this.availOld = Math.max(0, oldTarget - (int) todayCount.oldCount());
        }

        double projectedOldRatio() {
            double denom = todayCount.totalCount() + allocUnits;
            return denom <= 0 ? 1.0 : (todayCount.oldCount() + oldUnits) / denom;
        }
    }

    private final BulkAutoScheduleRepository scheduleRepository;
    private final BulkAutoRunLogRepository runLogRepository;
    private final OpConsultationRepository consultationRepository;
    private final OpDepartmentRepository opDepartmentRepository;
    private final BulkRegistrationService bulkRegistrationService;

    public BulkAutoSchedulerService(
        BulkAutoScheduleRepository scheduleRepository,
        BulkAutoRunLogRepository runLogRepository,
        OpConsultationRepository consultationRepository,
        OpDepartmentRepository opDepartmentRepository,
        BulkRegistrationService bulkRegistrationService
    ) {
        this.scheduleRepository = scheduleRepository;
        this.runLogRepository = runLogRepository;
        this.consultationRepository = consultationRepository;
        this.opDepartmentRepository = opDepartmentRepository;
        this.bulkRegistrationService = bulkRegistrationService;
    }

    // ---- CRUD & Progress ----

    @Transactional(readOnly = true)
    public List<ScheduleResponse> listSchedules() {
        return scheduleRepository.findAllByOrderByIdDesc().stream()
            .map(ScheduleResponse::from)
            .toList();
    }

    @Transactional
    public ScheduleResponse createSchedule(ScheduleRequest r) {
        BulkAutoSchedule s = new BulkAutoSchedule();
        applyRequest(s, r);
        return ScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public ScheduleResponse updateSchedule(Long id, ScheduleRequest r) {
        BulkAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auto schedule not found"));
        applyRequest(s, r);
        return ScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public ScheduleResponse toggleSchedule(Long id) {
        BulkAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auto schedule not found"));
        s.setEnabled(!s.isEnabled());
        return ScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public void deleteSchedule(Long id) {
        if (!scheduleRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Auto schedule not found");
        }
        scheduleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<RunLogResponse> listLogs(Long scheduleId, int limit) {
        int safeLimit = Math.min(Math.max(1, limit), 100);
        List<BulkAutoRunLog> logs = scheduleId != null
            ? runLogRepository.findByScheduleIdOrderByRunAtDescIdDesc(scheduleId, PageRequest.of(0, safeLimit))
            : runLogRepository.findAllByOrderByRunAtDescIdDesc(PageRequest.of(0, safeLimit));
        return logs.stream().map(RunLogResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ScheduleProgressResponse getTodayProgress(Long scheduleId) {
        BulkAutoSchedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auto schedule not found"));
        LocalDate today = LocalDate.now();
        Map<String, DeptTodayCount> counts = loadTodayCounts(today);

        int totalTarget = 0;
        long totalActual = 0L;
        long totalSystem = 0L;
        long totalRemaining = 0L;

        List<DepartmentProgressDto> deptRows = new ArrayList<>();
        for (BulkAutoScheduleItem item : schedule.getItems()) {
            int target = item.totalTarget();
            if (target <= 0) continue;
            DeptTodayCount c = counts.getOrDefault(item.getSpecialization().trim().toLowerCase(), DeptTodayCount.ZERO);
            long totalToday = c.totalCount();
            long remaining = Math.max(0L, target - totalToday);
            totalTarget += target;
            totalActual += c.actualCount();
            totalSystem += c.systemCount();
            totalRemaining += remaining;
            deptRows.add(new DepartmentProgressDto(
                item.getSpecialization(),
                target,
                c.actualCount(),
                c.systemCount(),
                totalToday,
                remaining
            ));
        }

        return new ScheduleProgressResponse(
            schedule.getId(),
            schedule.getName(),
            today,
            totalTarget,
            totalActual,
            totalSystem,
            totalActual + totalSystem,
            totalRemaining,
            deptRows
        );
    }

    // ---- Background Scheduler & Manual Trigger ----

    @Scheduled(fixedDelay = 60000L)
    public synchronized void runScheduledTick() {
        executeDueSchedules(LocalDateTime.now());
    }

    @Transactional
    public synchronized void executeDueSchedules(LocalDateTime now) {
        List<BulkAutoSchedule> enabled = scheduleRepository.findByEnabledTrueOrderByIdAsc();
        for (BulkAutoSchedule schedule : enabled) {
            if (!isDueForAutoRun(schedule, now)) {
                continue;
            }
            try {
                executeScheduleInternal(schedule, now, false);
            } catch (Exception ex) {
                log.warn("Auto bulk registration tick failed for schedule {}: {}", schedule.getId(), ex.getMessage());
            }
        }
    }

    @Transactional
    public synchronized RunLogResponse runScheduleNow(Long scheduleId) {
        BulkAutoSchedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auto schedule not found"));
        return RunLogResponse.from(executeScheduleInternal(schedule, LocalDateTime.now(), true));
    }

    BulkAutoRunLog executeScheduleInternal(BulkAutoSchedule schedule, LocalDateTime now, boolean manualTrigger) {
        String triggerType = manualTrigger ? "MANUAL" : "AUTO";
        Map<String, DeptTodayCount> todayCounts = loadTodayCounts(now.toLocalDate());

        double fraction = computeElapsedFraction(
            schedule.getStartTime(),
            schedule.getEndTime(),
            now.toLocalTime(),
            schedule.getIntervalMinutes(),
            manualTrigger
        );

        int runCap = resolveRunCap(schedule, fraction);
        int minOldPercent = schedule.getMinOldPercent() != null
            ? Math.max(0, Math.min(100, schedule.getMinOldPercent()))
            : 25;

        List<MutableDeptAllocation> pending = new ArrayList<>();
        for (BulkAutoScheduleItem item : schedule.getItems()) {
            int dailyTarget = item.totalTarget();
            if (dailyTarget <= 0) {
                continue;
            }
            String specKey = item.getSpecialization().trim().toLowerCase();
            DeptTodayCount todayCount = todayCounts.getOrDefault(specKey, DeptTodayCount.ZERO);
            long currentToday = todayCount.totalCount();
            long expectedByNow = Math.round(dailyTarget * fraction);
            int maxRemainingOverall = (int) Math.max(0L, dailyTarget - currentToday);
            int pacedGap = (int) Math.max(0L, expectedByNow - currentToday);
            int effectiveGap = Math.min(maxRemainingOverall, pacedGap);
            if (effectiveGap > 0) {
                pending.add(new MutableDeptAllocation(item, todayCount, effectiveGap));
            }
        }

        List<MutableDeptAllocation> chosen = allocateAcrossDepartments(
            pending, runCap, schedule.isSpreadAcrossDepartments()
        );
        assignNewAndOldSplits(chosen, minOldPercent);

        List<BulkGenerationRequest.SpecializationCount> batchItems = new ArrayList<>();
        List<String> deptSummaries = new ArrayList<>();
        for (MutableDeptAllocation d : chosen) {
            if (d.allocUnits <= 0) {
                continue;
            }
            int[] newGender = splitByGender(
                d.newUnits, d.item.getNewMaleTarget(), d.item.getNewFemaleTarget()
            );
            int[] oldGender = splitByGender(
                d.oldUnits, d.item.getOldMaleTarget(), d.item.getOldFemaleTarget()
            );
            batchItems.add(new BulkGenerationRequest.SpecializationCount(
                d.item.getSpecialization(),
                newGender[0],
                newGender[1],
                oldGender[0],
                oldGender[1]
            ));
            deptSummaries.add(d.item.getSpecialization() + ":+" + d.allocUnits);
        }

        schedule.setLastRunAt(now);
        scheduleRepository.save(schedule);

        if (batchItems.isEmpty()) {
            BulkAutoRunLog skipped = new BulkAutoRunLog();
            skipped.setScheduleId(schedule.getId());
            skipped.setScheduleName(schedule.getName());
            skipped.setRunAt(now);
            skipped.setTriggerType(triggerType);
            skipped.setGeneratedTotal(0);
            skipped.setNewCount(0);
            skipped.setOldCount(0);
            skipped.setStatus("SKIPPED");
            skipped.setSummaryText(
                "Target pace already satisfied by today's existing OP visits (pace="
                    + Math.round(fraction * 100) + "%)."
            );
            return runLogRepository.save(skipped);
        }

        try {
            BulkGenerationResponse generated = bulkRegistrationService.generateBulkPatients(
                new BulkGenerationRequest(batchItems, now)
            );
            BulkAutoRunLog ok = new BulkAutoRunLog();
            ok.setScheduleId(schedule.getId());
            ok.setScheduleName(schedule.getName());
            ok.setRunAt(now);
            ok.setTriggerType(triggerType);
            ok.setGeneratedTotal(generated.totalGenerated());
            ok.setNewCount(generated.totalNewGenerated());
            ok.setOldCount(generated.totalOldGenerated());
            ok.setStatus("SUCCESS");
            ok.setSummaryText(String.join(", ", deptSummaries) + " (pace=" + Math.round(fraction * 100) + "%)");
            return runLogRepository.save(ok);
        } catch (Exception ex) {
            BulkAutoRunLog failed = new BulkAutoRunLog();
            failed.setScheduleId(schedule.getId());
            failed.setScheduleName(schedule.getName());
            failed.setRunAt(now);
            failed.setTriggerType(triggerType);
            failed.setGeneratedTotal(0);
            failed.setNewCount(0);
            failed.setOldCount(0);
            failed.setStatus("FAILED");
            failed.setSummaryText(String.join(", ", deptSummaries));
            failed.setErrorMessage(trimToMax(ex.getMessage(), 950));
            return runLogRepository.save(failed);
        }
    }

    // ---- Package-private / Testable Helpers ----

    boolean isDueForAutoRun(BulkAutoSchedule schedule, LocalDateTime now) {
        if (!schedule.isEnabled()) {
            return false;
        }
        String dayName = now.getDayOfWeek().name();
        Set<String> allowedDays = parseActiveDays(schedule.getActiveDays());
        if (!allowedDays.contains(dayName)) {
            return false;
        }
        LocalTime t = now.toLocalTime();
        if (t.isBefore(schedule.getStartTime()) || t.isAfter(schedule.getEndTime())) {
            return false;
        }
        if (schedule.getLastRunAt() != null && schedule.getLastRunAt().toLocalDate().equals(now.toLocalDate())) {
            long minsSinceLast = Duration.between(schedule.getLastRunAt(), now).toMinutes();
            int interval = schedule.getIntervalMinutes() != null ? schedule.getIntervalMinutes() : 15;
            if (minsSinceLast < interval) {
                return false;
            }
        }
        return true;
    }

    double computeElapsedFraction(
        LocalTime startTime,
        LocalTime endTime,
        LocalTime currentTime,
        Integer intervalMinutes,
        boolean manualTrigger
    ) {
        long windowSeconds = Duration.between(startTime, endTime).getSeconds();
        if (windowSeconds <= 0) {
            return 1.0;
        }
        int intervalSec = (intervalMinutes != null && intervalMinutes > 0 ? intervalMinutes : 15) * 60;
        if (!currentTime.isBefore(endTime)) {
            return 1.0;
        }
        if (currentTime.isBefore(startTime)) {
            if (!manualTrigger) {
                return 0.0;
            }
            // Allow manual smoke-tests prior to startTime to advance by one slice.
            return Math.min(1.0, Math.max(0.1, (double) intervalSec / windowSeconds));
        }
        long elapsedSeconds = Duration.between(startTime, currentTime).getSeconds();
        long remainingSeconds = windowSeconds - elapsedSeconds;
        if (remainingSeconds <= intervalSec) {
            return 1.0;
        }
        return Math.min(1.0, Math.max(0.0, (double) elapsedSeconds / windowSeconds));
    }

    int resolveRunCap(BulkAutoSchedule schedule, double fraction) {
        int maxPerRun = schedule.getMaxUnitsPerRun() != null && schedule.getMaxUnitsPerRun() > 0
            ? schedule.getMaxUnitsPerRun()
            : 20;
        int minPerRun = schedule.getMinUnitsPerRun() != null && schedule.getMinUnitsPerRun() > 0
            ? Math.min(maxPerRun, schedule.getMinUnitsPerRun())
            : Math.max(1, (int) Math.round(maxPerRun * 0.6));
        if (fraction >= 1.0 || minPerRun >= maxPerRun) {
            return maxPerRun;
        }
        return ThreadLocalRandom.current().nextInt(minPerRun, maxPerRun + 1);
    }

    private List<MutableDeptAllocation> allocateAcrossDepartments(
        List<MutableDeptAllocation> pending,
        int maxPerRun,
        boolean spreadAcrossDepartments
    ) {
        if (pending.isEmpty() || maxPerRun <= 0) {
            return List.of();
        }
        if (!spreadAcrossDepartments) {
            int remainingCap = maxPerRun;
            List<MutableDeptAllocation> seq = new ArrayList<>();
            for (MutableDeptAllocation d : pending) {
                if (remainingCap <= 0) break;
                d.allocUnits = Math.min(d.pacedGap, remainingCap);
                remainingCap -= d.allocUnits;
                if (d.allocUnits > 0) seq.add(d);
            }
            return seq;
        }

        Random rng = ThreadLocalRandom.current();
        List<MutableDeptAllocation> sorted = new ArrayList<>(pending);
        sorted.sort(
            Comparator.comparingInt((MutableDeptAllocation d) -> d.pacedGap).reversed()
                .thenComparing(Comparator.comparingInt((MutableDeptAllocation d) -> d.dailyTarget).reversed())
                .thenComparing(d -> d.item.getSpecialization())
        );

        int totalPending = sorted.stream().mapToInt(d -> d.pacedGap).sum();
        if (totalPending <= maxPerRun) {
            for (MutableDeptAllocation d : sorted) {
                d.allocUnits = d.pacedGap;
            }
            Collections.shuffle(sorted, rng);
            return sorted;
        }

        // Allocate proportional base shares without forcing a 1-unit floor on every small department,
        // then draw remaining units randomly weighted by fractional gap so small departments rotate naturally.
        double[] remWeights = new double[sorted.size()];
        int assigned = 0;
        for (int i = 0; i < sorted.size(); i++) {
            MutableDeptAllocation d = sorted.get(i);
            double exact = ((double) d.pacedGap * maxPerRun) / totalPending;
            int base = Math.min(d.pacedGap, (int) Math.floor(exact));
            d.allocUnits = base;
            assigned += base;
            remWeights[i] = d.allocUnits < d.pacedGap ? Math.max(0.0, exact - base) : 0.0;
        }

        int left = maxPerRun - assigned;
        while (left > 0) {
            int pickedIdx = pickWeightedIndex(sorted, remWeights, rng);
            if (pickedIdx < 0) break;
            sorted.get(pickedIdx).allocUnits++;
            remWeights[pickedIdx] = 0.0;
            left--;
        }

        List<MutableDeptAllocation> chosen = sorted.stream()
            .filter(d -> d.allocUnits > 0)
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(chosen, rng);
        return chosen;
    }

    private int pickWeightedIndex(List<MutableDeptAllocation> sorted, double[] remWeights, Random rng) {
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
        for (MutableDeptAllocation d : sorted) {
            if (d.allocUnits < d.pacedGap) {
                fallbackGapTotal += (d.pacedGap - d.allocUnits);
            }
        }
        if (fallbackGapTotal <= 0) {
            return -1;
        }
        int r = rng.nextInt(fallbackGapTotal);
        int acc = 0;
        for (int i = 0; i < sorted.size(); i++) {
            MutableDeptAllocation d = sorted.get(i);
            if (d.allocUnits < d.pacedGap) {
                acc += (d.pacedGap - d.allocUnits);
                if (r < acc) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void assignNewAndOldSplits(List<MutableDeptAllocation> chosen, int minOldPercent) {
        double minOldRatio = Math.max(0, Math.min(100, minOldPercent)) / 100.0;

        for (MutableDeptAllocation d : chosen) {
            int maxOldAllowed = Math.min(d.allocUnits, d.availOld);
            int minOldAllowed = Math.max(0, d.allocUnits - d.availNew);
            long propOld = Math.round(((double) d.oldTarget * d.allocUnits) / Math.max(1, d.dailyTarget));

            int desiredOld = (int) propOld;
            if (d.oldTarget > 0 && d.availOld > 0 && minOldRatio > 0.0) {
                long requiredOldCum = Math.min(
                    d.oldTarget,
                    (long) Math.ceil(minOldRatio * (d.todayCount.totalCount() + d.allocUnits))
                );
                int cumDeficit = (int) Math.max(0L, requiredOldCum - d.todayCount.oldCount());
                int batchFloor = d.allocUnits >= 2 ? (int) Math.ceil(minOldRatio * d.allocUnits) : 0;
                desiredOld = Math.max(desiredOld, Math.max(cumDeficit, batchFloor));
            } else if (d.oldTarget <= 0 || d.availOld <= 0) {
                desiredOld = 0;
            }

            d.oldUnits = Math.min(maxOldAllowed, Math.max(minOldAllowed, desiredOld));
            d.newUnits = d.allocUnits - d.oldUnits;
        }

        // Batch-level safeguard for small ticks (1-6 units across departments) when Old target is available.
        if (minOldRatio <= 0.0) {
            return;
        }
        List<MutableDeptAllocation> oldEligible = chosen.stream()
            .filter(d -> d.oldTarget > 0 && d.availOld > 0)
            .toList();
        if (oldEligible.isEmpty()) {
            return;
        }

        int eligibleBatchUnits = oldEligible.stream().mapToInt(d -> d.allocUnits).sum();
        int maxPossibleBatchOld = oldEligible.stream()
            .mapToInt(d -> Math.min(d.allocUnits, d.availOld))
            .sum();
        int targetBatchOld = Math.min(
            maxPossibleBatchOld,
            (int) Math.ceil(minOldRatio * eligibleBatchUnits)
        );
        int currentBatchOld = oldEligible.stream().mapToInt(d -> d.oldUnits).sum();

        while (currentBatchOld < targetBatchOld) {
            MutableDeptAllocation pick = oldEligible.stream()
                .filter(d -> d.newUnits > 0 && d.oldUnits < d.availOld)
                .min(
                    Comparator.comparingDouble(MutableDeptAllocation::projectedOldRatio)
                        .thenComparing(Comparator.comparingInt((MutableDeptAllocation d) -> d.availOld - d.oldUnits).reversed())
                )
                .orElse(null);
            if (pick == null) {
                break;
            }
            pick.newUnits--;
            pick.oldUnits++;
            currentBatchOld++;
        }
    }

    private int[] splitByGender(int units, int maleTarget, int femaleTarget) {
        if (units <= 0) {
            return new int[]{0, 0};
        }
        int total = maleTarget + femaleTarget;
        if (total <= 0) {
            int m = (units + 1) / 2;
            return new int[]{m, units - m};
        }
        int male = (int) Math.round(((double) maleTarget * units) / total);
        male = Math.max(0, Math.min(units, male));
        return new int[]{male, units - male};
    }

    int[] allocateBuckets(int totalUnits, int nmTarget, int nfTarget, int omTarget, int ofTarget) {
        int[] targets = {nmTarget, nfTarget, omTarget, ofTarget};
        int sumTargets = nmTarget + nfTarget + omTarget + ofTarget;
        if (sumTargets <= 0 || totalUnits <= 0) {
            return new int[]{0, 0, 0, 0};
        }
        if (totalUnits >= sumTargets) {
            return targets;
        }
        int[] alloc = new int[4];
        double[] remainders = new double[4];
        int assigned = 0;
        for (int i = 0; i < 4; i++) {
            double exact = ((double) targets[i] * totalUnits) / sumTargets;
            alloc[i] = (int) Math.floor(exact);
            remainders[i] = exact - alloc[i];
            assigned += alloc[i];
        }
        while (assigned < totalUnits) {
            int bestIdx = -1;
            double bestRem = -1.0;
            for (int i = 0; i < 4; i++) {
                if (alloc[i] < targets[i] && remainders[i] > bestRem) {
                    bestRem = remainders[i];
                    bestIdx = i;
                }
            }
            if (bestIdx < 0) break;
            alloc[bestIdx]++;
            remainders[bestIdx] = -1.0;
            assigned++;
        }
        return alloc;
    }

    private Map<String, DeptTodayCount> loadTodayCounts(LocalDate date) {
        Map<String, long[]> raw = new HashMap<>();
        for (Object[] row : consultationRepository.countGroupedBySpecializationAndSource(date)) {
            String spec = row[0] != null ? row[0].toString().trim().toLowerCase() : "";
            String source = row[1] != null ? row[1].toString().trim().toUpperCase() : "ACTUAL";
            String regType;
            long count;
            if (row.length >= 4) {
                regType = row[2] != null ? row[2].toString().trim().toUpperCase() : "NEW";
                count = ((Number) row[3]).longValue();
            } else {
                regType = "NEW";
                count = ((Number) row[2]).longValue();
            }
            // [actual, system, newCount, oldCount]
            long[] bucket = raw.computeIfAbsent(spec, k -> new long[4]);
            if ("SYSTEM".equals(source)) {
                bucket[1] += count;
            } else {
                bucket[0] += count;
            }
            if ("OLD".equals(regType)) {
                bucket[3] += count;
            } else {
                bucket[2] += count;
            }
        }
        Map<String, DeptTodayCount> out = new HashMap<>();
        for (Map.Entry<String, long[]> e : raw.entrySet()) {
            long[] b = e.getValue();
            out.put(e.getKey(), new DeptTodayCount(b[0], b[1], b[2], b[3]));
        }
        return out;
    }

    private void applyRequest(BulkAutoSchedule s, ScheduleRequest r) {
        if (!r.endTime().isAfter(r.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        List<String> cleanedDays = new ArrayList<>();
        for (String d : r.activeDays()) {
            if (d == null || d.isBlank()) continue;
            String up = d.trim().toUpperCase();
            if (!VALID_DAYS.contains(up)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid weekday: " + d);
            }
            if (!cleanedDays.contains(up)) {
                cleanedDays.add(up);
            }
        }
        if (cleanedDays.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one active weekday");
        }

        int totalTarget = 0;
        List<BulkAutoScheduleItem> nextItems = new ArrayList<>();
        for (ScheduleItemRequest itemReq : r.items()) {
            if (itemReq.totalTarget() <= 0) {
                continue;
            }
            String specName = itemReq.specialization().trim();
            OpDepartment dept = opDepartmentRepository.findByNameIgnoreCase(specName)
                .filter(OpDepartment::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Active OP department not found: " + specName
                ));
            BulkAutoScheduleItem item = new BulkAutoScheduleItem();
            item.setSchedule(s);
            item.setSpecialization(dept.getName());
            item.setNewMaleTarget(itemReq.newMaleTarget());
            item.setNewFemaleTarget(itemReq.newFemaleTarget());
            item.setOldMaleTarget(itemReq.oldMaleTarget());
            item.setOldFemaleTarget(itemReq.oldFemaleTarget());
            nextItems.add(item);
            totalTarget += item.totalTarget();
        }
        if (totalTarget <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Configure a positive target for at least one department"
            );
        }

        if (r.minUnitsPerRun() != null && r.minUnitsPerRun() > r.maxUnitsPerRun()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Minimum units per run cannot exceed maximum units per run"
            );
        }

        s.setName(r.name().trim());
        s.setStartTime(r.startTime());
        s.setEndTime(r.endTime());
        s.setIntervalMinutes(r.intervalMinutes());
        s.setActiveDays(String.join(",", cleanedDays));
        s.setMinUnitsPerRun(
            r.minUnitsPerRun() != null
                ? r.minUnitsPerRun()
                : Math.max(1, (int) Math.round(r.maxUnitsPerRun() * 0.6))
        );
        s.setMaxUnitsPerRun(r.maxUnitsPerRun());
        s.setSpreadAcrossDepartments(r.spreadAcrossDepartments() == null || r.spreadAcrossDepartments());
        s.setMinOldPercent(r.minOldPercent() != null ? Math.max(0, Math.min(100, r.minOldPercent())) : 25);
        if (r.enabled() != null) {
            s.setEnabled(r.enabled());
        }
        s.getItems().clear();
        s.getItems().addAll(nextItems);
    }

    private Set<String> parseActiveDays(String raw) {
        if (raw == null || raw.isBlank()) return Set.of();
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .map(String::toUpperCase)
            .filter(s -> !s.isBlank())
            .collect(Collectors.toSet());
    }

    private String trimToMax(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
