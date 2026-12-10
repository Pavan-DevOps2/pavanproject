package com.hospital.management.service;

import com.hospital.management.dto.BulkIpGenerationRequest;
import com.hospital.management.dto.BulkIpGenerationResponse;
import com.hospital.management.dto.BulkIpSummaryResponse;
import com.hospital.management.dto.IpAutoDtos.*;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAutoRunLog;
import com.hospital.management.entity.IpAutoSchedule;
import com.hospital.management.entity.IpAutoScheduleItem;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAutoRunLogRepository;
import com.hospital.management.repository.IpAutoScheduleRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.WardBedRepository;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class IpAutoSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(IpAutoSchedulerService.class);
    private static final Set<Integer> ALLOWED_OCCUPANCY_TARGETS = Set.of(75, 80, 85, 90);
    private static final Set<String> VALID_DAYS = Arrays.stream(DayOfWeek.values())
        .map(DayOfWeek::name)
        .collect(Collectors.toSet());

    private record BedStats(long totalActiveBeds, long occupiedBeds, long availableBeds) {
        double occupancyPct() {
            if (totalActiveBeds <= 0) return 0.0;
            return Math.round((occupiedBeds * 1000.0) / totalActiveBeds) / 10.0;
        }
    }

    private static final class DeptCapacity {
        final String department;
        int availMale;
        int availFemale;
        int availTotalBeds;
        int allocMale;
        int allocFemale;

        DeptCapacity(BulkIpSummaryResponse.DepartmentAvailability d) {
            this.department = d.department();
            this.availMale = (int) Math.min(d.eligibleOpMale(), d.availableMaleBeds());
            this.availFemale = (int) Math.min(d.eligibleOpFemale(), d.availableFemaleBeds());
            this.availTotalBeds = (int) Math.min(d.availableTotalBeds(), (long) availMale + availFemale);
        }

        int remainingBeds() {
            return Math.max(0, availTotalBeds - (allocMale + allocFemale));
        }
    }

    private final IpAutoScheduleRepository scheduleRepository;
    private final IpAutoRunLogRepository runLogRepository;
    private final IpAdmissionRepository admissionRepository;
    private final IpWardRepository wardRepository;
    private final WardBedRepository wardBedRepository;
    private final IpAdmissionService ipAdmissionService;
    private final BulkIpAdmissionService bulkIpAdmissionService;
    private final ModelCaseSheetExecutionService caseSheetExecutionService;

    public IpAutoSchedulerService(
        IpAutoScheduleRepository scheduleRepository,
        IpAutoRunLogRepository runLogRepository,
        IpAdmissionRepository admissionRepository,
        IpWardRepository wardRepository,
        WardBedRepository wardBedRepository,
        IpAdmissionService ipAdmissionService,
        BulkIpAdmissionService bulkIpAdmissionService,
        ModelCaseSheetExecutionService caseSheetExecutionService
    ) {
        this.scheduleRepository = scheduleRepository;
        this.runLogRepository = runLogRepository;
        this.admissionRepository = admissionRepository;
        this.wardRepository = wardRepository;
        this.wardBedRepository = wardBedRepository;
        this.ipAdmissionService = ipAdmissionService;
        this.bulkIpAdmissionService = bulkIpAdmissionService;
        this.caseSheetExecutionService = caseSheetExecutionService;
    }

    // ---- CRUD & Summary ----

    @Transactional(readOnly = true)
    public List<IpAutoScheduleResponse> listSchedules() {
        return scheduleRepository.findAllByOrderByIdDesc().stream()
            .map(IpAutoScheduleResponse::from)
            .toList();
    }

    @Transactional
    public IpAutoScheduleResponse createSchedule(IpAutoScheduleRequest r) {
        IpAutoSchedule s = new IpAutoSchedule();
        applyRequest(s, r);
        return IpAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public IpAutoScheduleResponse updateSchedule(Long id, IpAutoScheduleRequest r) {
        IpAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP auto schedule not found"));
        applyRequest(s, r);
        return IpAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public IpAutoScheduleResponse toggleSchedule(Long id) {
        IpAutoSchedule s = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP auto schedule not found"));
        s.setEnabled(!s.isEnabled());
        return IpAutoScheduleResponse.from(scheduleRepository.save(s));
    }

    @Transactional
    public void deleteSchedule(Long id) {
        if (!scheduleRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "IP auto schedule not found");
        }
        scheduleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<IpAutoRunLogResponse> listLogs(Long scheduleId, int limit) {
        int safeLimit = Math.min(Math.max(1, limit), 100);
        List<IpAutoRunLog> logs = scheduleId != null
            ? runLogRepository.findByScheduleIdOrderByRunAtDescIdDesc(scheduleId, PageRequest.of(0, safeLimit))
            : runLogRepository.findAllByOrderByRunAtDescIdDesc(PageRequest.of(0, safeLimit));
        return logs.stream().map(IpAutoRunLogResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IpOccupancySummaryResponse getOccupancySummary() {
        BedStats stats = loadBedStats();
        LocalDateTime now = LocalDateTime.now();
        List<IpAdmission> active = admissionRepository.findByStatus("ADMITTED");
        long systemCount = active.stream().filter(a -> "SYSTEM".equalsIgnoreCase(a.getDataSource())).count();
        long actualCount = active.size() - systemCount;
        long dueDischarge = active.stream()
            .filter(a -> isEligibleForAutoDischarge(a, 24, now))
            .count();

        return new IpOccupancySummaryResponse(
            stats.totalActiveBeds(),
            stats.occupiedBeds(),
            stats.availableBeds(),
            stats.occupancyPct(),
            systemCount,
            actualCount,
            dueDischarge
        );
    }

    // ---- Background Scheduler & Manual Trigger ----

    @Scheduled(fixedDelay = 60000L)
    public synchronized void runScheduledTick() {
        executeDueSchedules(LocalDateTime.now());
    }

    @Transactional
    public synchronized void executeDueSchedules(LocalDateTime now) {
        List<IpAutoSchedule> enabled = scheduleRepository.findByEnabledTrueOrderByIdAsc();
        for (IpAutoSchedule schedule : enabled) {
            if (!isDueForAutoRun(schedule, now)) {
                continue;
            }
            try {
                executeScheduleInternal(schedule, now, false);
            } catch (Exception ex) {
                log.warn("IP auto schedule tick failed for schedule {}: {}", schedule.getId(), ex.getMessage());
            }
        }
    }

    @Transactional
    public synchronized IpAutoRunLogResponse runScheduleNow(Long scheduleId) {
        IpAutoSchedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP auto schedule not found"));
        return IpAutoRunLogResponse.from(executeScheduleInternal(schedule, LocalDateTime.now(), true));
    }

    IpAutoRunLog executeScheduleInternal(IpAutoSchedule schedule, LocalDateTime now, boolean manualTrigger) {
        String triggerType = manualTrigger ? "MANUAL" : "AUTO";
        int targetPct = ALLOWED_OCCUPANCY_TARGETS.contains(schedule.getMinOccupancyPercent())
            ? schedule.getMinOccupancyPercent()
            : 80;
        BedStats before = loadBedStats();
        int requiredBeds = before.totalActiveBeds() > 0
            ? (int) Math.ceil(before.totalActiveBeds() * (targetPct / 100.0))
            : 0;
        int deficitBefore = Math.max(0, requiredBeds - (int) before.occupiedBeds());
        double fraction = computeElapsedFraction(
            schedule.getStartTime(),
            schedule.getEndTime(),
            now.toLocalTime(),
            schedule.getIntervalMinutes(),
            manualTrigger
        );

        int daysProgressed = 0;
        int dischargedCount = 0;
        int admittedCount = 0;

        try {
            // 1. Progress active SYSTEM patients' Model Case Sheet days up to today
            List<IpAdmission> activeSystem = admissionRepository.findByStatus("ADMITTED").stream()
                .filter(a -> "SYSTEM".equalsIgnoreCase(a.getDataSource()))
                .sorted(Comparator.comparing(IpAdmission::getAdmitDateTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

            for (IpAdmission adm : activeSystem) {
                if (adm.getModelCaseSheetId() != null) {
                    int prevDay = adm.getLastCaseDayApplied() != null ? adm.getLastCaseDayApplied() : 0;
                    caseSheetExecutionService.syncElapsedDays(adm, now);
                    int nextDay = adm.getLastCaseDayApplied() != null ? adm.getLastCaseDayApplied() : 0;
                    if (nextDay > prevDay) {
                        daysProgressed += (nextDay - prevDay);
                    }
                }
            }

            // 2. Auto-Discharge eligible SYSTEM patients without dropping below target occupancy
            int minStayHours = schedule.getMinStayHours() != null && schedule.getMinStayHours() > 0
                ? schedule.getMinStayHours()
                : 24;
            int maxDischarges = schedule.getMaxDischargesPerRun() != null ? Math.max(0, schedule.getMaxDischargesPerRun()) : 10;
            int maxAdmissions = schedule.getMaxAdmissionsPerRun() != null ? Math.max(1, schedule.getMaxAdmissionsPerRun()) : 15;

            if (schedule.isAutoDischargeEnabled() && maxDischarges > 0) {
                List<IpAdmission> dischargeCandidates = activeSystem.stream()
                    .filter(a -> isEligibleForAutoDischarge(a, minStayHours, now))
                    .toList();

                if (!dischargeCandidates.isEmpty()) {
                    BulkIpSummaryResponse summaryBefore = bulkIpAdmissionService.getSummary(true, now.toLocalDate());
                    Set<String> prefDepts = parseDeptFilter(schedule.getPreferredDepartmentsCsv());
                    int backfillCapacity = summaryBefore.departments().stream()
                        .filter(d -> prefDepts.isEmpty() || prefDepts.contains(d.department().toLowerCase(Locale.ROOT)))
                        .mapToInt(d -> new DeptCapacity(d).remainingBeds())
                        .sum();

                    int surplusBeds = Math.max(0, (int) (before.occupiedBeds() - requiredBeds));
                    int allowedDischarges = Math.min(maxDischarges, surplusBeds + Math.min(backfillCapacity, maxAdmissions));

                    for (IpAdmission cand : dischargeCandidates) {
                        if (dischargedCount >= allowedDischarges) break;
                        if (schedule.isCreateDischargeSummary() && cand.getModelCaseSheetId() != null) {
                            caseSheetExecutionService.finalizeDischargeFromCaseSheet(cand);
                        }
                        ipAdmissionService.discharge(cand.getIpid(), "AVAILABLE");
                        dischargedCount++;
                    }
                }
            }

            // 3. Auto-Admit using configured department Male/Female targets + min occupancy top-up,
            //    paced evenly across the configured [startTime, endTime] window.
            BedStats mid = loadBedStats();
            int deficit = Math.max(0, requiredBeds - (int) mid.occupiedBeds());
            boolean hasExplicitTargets = schedule.getItems() != null
                && schedule.getItems().stream().anyMatch(it -> it.totalTarget() > 0);

            if (deficit > 0 || hasExplicitTargets) {
                BulkIpSummaryResponse summary = bulkIpAdmissionService.getSummary(true, now.toLocalDate());
                Set<String> prefDepts = parseDeptFilter(schedule.getPreferredDepartmentsCsv());
                List<DeptCapacity> capacities = summary.departments().stream()
                    .filter(d -> prefDepts.isEmpty() || prefDepts.contains(d.department().toLowerCase(Locale.ROOT)))
                    .map(DeptCapacity::new)
                    .filter(c -> c.remainingBeds() > 0)
                    .collect(Collectors.toCollection(ArrayList::new));

                if (!capacities.isEmpty()) {
                    LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
                    LocalDateTime endOfDay = startOfDay.plusDays(1).minusNanos(1);
                    List<IpAdmission> todayAdmissions = admissionRepository.findForReport(startOfDay, endOfDay);
                    int todaySystemAdmitted = 0;
                    Map<String, Integer> todayMaleByDept = new HashMap<>();
                    Map<String, Integer> todayFemaleByDept = new HashMap<>();
                    if (todayAdmissions != null) {
                        for (IpAdmission adm : todayAdmissions) {
                            if ("SYSTEM".equalsIgnoreCase(adm.getDataSource())) {
                                todaySystemAdmitted++;
                            }
                            if (adm.getSpecialization() == null || adm.getPatient() == null) continue;
                            String deptKey = adm.getSpecialization().trim().toLowerCase(Locale.ROOT);
                            String gender = adm.getPatient().getGender();
                            if ("Male".equalsIgnoreCase(gender)) {
                                todayMaleByDept.merge(deptKey, 1, Integer::sum);
                            } else if ("Female".equalsIgnoreCase(gender)) {
                                todayFemaleByDept.merge(deptKey, 1, Integer::sum);
                            }
                        }
                    }

                    int remainingBudget = maxAdmissions;
                    if (hasExplicitTargets && remainingBudget > 0) {
                        remainingBudget -= allocateDepartmentTargets(
                            capacities,
                            schedule.getItems(),
                            todayMaleByDept,
                            todayFemaleByDept,
                            fraction,
                            remainingBudget,
                            schedule.isSpreadAcrossDepartments()
                        );
                    }

                    int allocatedSoFar = capacities.stream().mapToInt(dc -> dc.allocMale + dc.allocFemale).sum();
                    int remainingDeficit = Math.max(0, deficit - allocatedSoFar);
                    if (remainingDeficit > 0 && remainingBudget > 0) {
                        int preExistingDeficit = Math.min(deficit, deficitBefore);
                        int sameRunDischargeGap = Math.max(0, deficit - deficitBefore);
                        int totalOccupancyWorkToday = todaySystemAdmitted + preExistingDeficit;
                        long expectedOccupancyWorkByNow = Math.round(totalOccupancyWorkToday * fraction);
                        int pacedPreExistingDeficit = Math.min(
                            preExistingDeficit,
                            Math.max(0, (int) (expectedOccupancyWorkByNow - todaySystemAdmitted))
                        );
                        int pacedTotalDeficit = Math.min(deficit, pacedPreExistingDeficit + sameRunDischargeGap);
                        int remainingPacedDeficit = Math.max(0, pacedTotalDeficit - allocatedSoFar);
                        int toAdmitExtra = Math.min(remainingDeficit, Math.min(remainingPacedDeficit, remainingBudget));

                        if (toAdmitExtra > 0) {
                            allocateAdmissions(
                                capacities,
                                toAdmitExtra,
                                schedule.isSpreadAcrossDepartments(),
                                todayMaleByDept,
                                todayFemaleByDept
                            );
                        }
                    }

                    List<BulkIpGenerationRequest.DepartmentGenderCount> items = capacities.stream()
                        .filter(dc -> dc.allocMale + dc.allocFemale > 0)
                        .map(dc -> new BulkIpGenerationRequest.DepartmentGenderCount(dc.department, dc.allocMale, dc.allocFemale))
                        .toList();

                    if (!items.isEmpty()) {
                        BulkIpGenerationResponse gen = bulkIpAdmissionService.generate(
                            new BulkIpGenerationRequest(items, now),
                            true
                        );
                        admittedCount = gen.totalAdmitted();
                    }
                }
            }

            schedule.setLastRunAt(now);
            scheduleRepository.save(schedule);

            BedStats after = loadBedStats();
            boolean changed = daysProgressed > 0 || dischargedCount > 0 || admittedCount > 0;
            IpAutoRunLog logRow = new IpAutoRunLog();
            logRow.setScheduleId(schedule.getId());
            logRow.setScheduleName(schedule.getName());
            logRow.setRunAt(now);
            logRow.setTriggerType(triggerType);
            logRow.setTargetOccupancyPct(targetPct);
            logRow.setTotalActiveBeds(after.totalActiveBeds());
            logRow.setOccupiedBefore(before.occupiedBeds());
            logRow.setOccupiedAfter(after.occupiedBeds());
            logRow.setOccupancyBeforePct(before.occupancyPct());
            logRow.setOccupancyAfterPct(after.occupancyPct());
            logRow.setDaysProgressedCount(daysProgressed);
            logRow.setDischargedCount(dischargedCount);
            logRow.setAdmittedCount(admittedCount);
            logRow.setStatus(changed ? "SUCCESS" : "SKIPPED");
            logRow.setSummaryText(String.format(
                "Occ: %.1f%% -> %.1f%% (Target >= %d%%, Pace: %d%%) | Progressed: %d day(s) | Discharged: %d | Admitted: %d",
                before.occupancyPct(), after.occupancyPct(), targetPct, Math.round(fraction * 100), daysProgressed, dischargedCount, admittedCount
            ));
            return runLogRepository.save(logRow);
        } catch (Exception ex) {
            schedule.setLastRunAt(now);
            scheduleRepository.save(schedule);

            BedStats after = loadBedStats();
            IpAutoRunLog failed = new IpAutoRunLog();
            failed.setScheduleId(schedule.getId());
            failed.setScheduleName(schedule.getName());
            failed.setRunAt(now);
            failed.setTriggerType(triggerType);
            failed.setTargetOccupancyPct(targetPct);
            failed.setTotalActiveBeds(after.totalActiveBeds());
            failed.setOccupiedBefore(before.occupiedBeds());
            failed.setOccupiedAfter(after.occupiedBeds());
            failed.setOccupancyBeforePct(before.occupancyPct());
            failed.setOccupancyAfterPct(after.occupancyPct());
            failed.setDaysProgressedCount(daysProgressed);
            failed.setDischargedCount(dischargedCount);
            failed.setAdmittedCount(admittedCount);
            failed.setStatus("FAILED");
            failed.setSummaryText("Failed during IP occupancy run");
            failed.setErrorMessage(trimToMax(ex.getMessage(), 950));
            return runLogRepository.save(failed);
        }
    }

    private static final class DeptTargetState {
        final String key;
        final DeptCapacity dc;
        final int targetTotal;
        final int satisfiedBeforeRun;
        int remMale;
        int remFemale;

        DeptTargetState(String key, DeptCapacity dc, int targetTotal, int satisfiedBeforeRun, int remMale, int remFemale) {
            this.key = key;
            this.dc = dc;
            this.targetTotal = targetTotal;
            this.satisfiedBeforeRun = satisfiedBeforeRun;
            this.remMale = remMale;
            this.remFemale = remFemale;
        }

        boolean canAllocate() {
            return dc.remainingBeds() > 0
                && ((remMale > 0 && dc.availMale > dc.allocMale) || (remFemale > 0 && dc.availFemale > dc.allocFemale));
        }

        double completionRatio() {
            return (double) (satisfiedBeforeRun + dc.allocMale + dc.allocFemale) / Math.max(1, targetTotal);
        }

        int totalRemaining() {
            return remMale + remFemale;
        }
    }

    private int allocateDepartmentTargets(
        List<DeptCapacity> capacities,
        List<IpAutoScheduleItem> targetItems,
        Map<String, Integer> todayMaleByDept,
        Map<String, Integer> todayFemaleByDept,
        double fraction,
        int budget,
        boolean spread
    ) {
        if (capacities.isEmpty() || targetItems == null || targetItems.isEmpty() || budget <= 0) {
            return 0;
        }

        Map<String, DeptCapacity> capByDept = new LinkedHashMap<>();
        for (DeptCapacity dc : capacities) {
            capByDept.put(dc.department.trim().toLowerCase(Locale.ROOT), dc);
        }

        List<DeptTargetState> states = new ArrayList<>();
        int activeTargetTotal = 0;
        int activeSatisfiedTotal = 0;

        for (IpAutoScheduleItem item : targetItems) {
            if (item.getDepartment() == null || item.totalTarget() <= 0) continue;
            String key = item.getDepartment().trim().toLowerCase(Locale.ROOT);
            int todayM = todayMaleByDept.getOrDefault(key, 0);
            int todayF = todayFemaleByDept.getOrDefault(key, 0);
            int satisfied = Math.min(item.getMaleTarget(), todayM) + Math.min(item.getFemaleTarget(), todayF);
            int remMale = Math.max(0, item.getMaleTarget() - todayM);
            int remFemale = Math.max(0, item.getFemaleTarget() - todayF);

            if (remMale == 0 && remFemale == 0) {
                activeTargetTotal += item.totalTarget();
                activeSatisfiedTotal += satisfied;
                continue;
            }

            DeptCapacity dc = capByDept.get(key);
            if (dc == null || dc.remainingBeds() <= 0) continue;
            boolean hasGenderCap = (remMale > 0 && dc.availMale > dc.allocMale)
                || (remFemale > 0 && dc.availFemale > dc.allocFemale);
            if (!hasGenderCap) continue;

            activeTargetTotal += item.totalTarget();
            activeSatisfiedTotal += satisfied;
            states.add(new DeptTargetState(key, dc, item.totalTarget(), satisfied, remMale, remFemale));
        }
        if (states.isEmpty()) return 0;

        long expectedTotalByNow = Math.round(activeTargetTotal * fraction);
        int pacedBudget = Math.max(0, (int) (expectedTotalByNow - activeSatisfiedTotal));
        int effectiveBudget = Math.min(budget, pacedBudget);
        if (effectiveBudget <= 0) return 0;

        int used = 0;
        if (spread) {
            while (used < effectiveBudget) {
                DeptTargetState best = states.stream()
                    .filter(DeptTargetState::canAllocate)
                    .min(
                        Comparator.comparingDouble(DeptTargetState::completionRatio)
                            .thenComparing(Comparator.comparingInt(DeptTargetState::totalRemaining).reversed())
                    )
                    .orElse(null);
                if (best == null) break;

                int curM = todayMaleByDept.getOrDefault(best.key, 0) + best.dc.allocMale;
                int curF = todayFemaleByDept.getOrDefault(best.key, 0) + best.dc.allocFemale;
                boolean canMale = best.remMale > 0 && best.dc.availMale > best.dc.allocMale;
                boolean canFemale = best.remFemale > 0 && best.dc.availFemale > best.dc.allocFemale;
                if (canMale && (!canFemale || curM <= curF)) {
                    best.dc.allocMale++;
                    best.remMale--;
                } else {
                    best.dc.allocFemale++;
                    best.remFemale--;
                }
                used++;
            }
        } else {
            for (DeptTargetState st : states) {
                while (used < effectiveBudget && st.canAllocate()) {
                    if (st.remMale > 0 && st.dc.availMale > st.dc.allocMale) {
                        st.dc.allocMale++;
                        st.remMale--;
                        used++;
                    } else if (st.remFemale > 0 && st.dc.availFemale > st.dc.allocFemale) {
                        st.dc.allocFemale++;
                        st.remFemale--;
                        used++;
                    } else {
                        break;
                    }
                }
            }
        }
        return used;
    }

    private void allocateAdmissions(
        List<DeptCapacity> capacities,
        int targetCount,
        boolean spread,
        Map<String, Integer> todayMaleByDept,
        Map<String, Integer> todayFemaleByDept
    ) {
        if (capacities.isEmpty() || targetCount <= 0) return;
        int remaining = targetCount;
        if (spread) {
            while (remaining > 0) {
                DeptCapacity best = null;
                int bestLoad = Integer.MAX_VALUE;
                for (DeptCapacity dc : capacities) {
                    if (dc.remainingBeds() <= 0) continue;
                    boolean hasCap = dc.availMale > dc.allocMale || dc.availFemale > dc.allocFemale;
                    if (!hasCap) continue;
                    String key = dc.department.trim().toLowerCase(Locale.ROOT);
                    int load = todayMaleByDept.getOrDefault(key, 0)
                        + todayFemaleByDept.getOrDefault(key, 0)
                        + dc.allocMale + dc.allocFemale;
                    if (load < bestLoad) {
                        bestLoad = load;
                        best = dc;
                    }
                }
                if (best == null) break;
                String key = best.department.trim().toLowerCase(Locale.ROOT);
                int curM = todayMaleByDept.getOrDefault(key, 0) + best.allocMale;
                int curF = todayFemaleByDept.getOrDefault(key, 0) + best.allocFemale;
                boolean pickMale = best.availMale > best.allocMale
                    && (curM <= curF || best.availFemale <= best.allocFemale);
                if (pickMale) {
                    best.allocMale++;
                } else {
                    best.allocFemale++;
                }
                remaining--;
            }
        } else {
            for (DeptCapacity dc : capacities) {
                while (remaining > 0 && dc.remainingBeds() > 0) {
                    if (dc.availMale > dc.allocMale) {
                        dc.allocMale++;
                        remaining--;
                    } else if (dc.availFemale > dc.allocFemale) {
                        dc.allocFemale++;
                        remaining--;
                    } else {
                        break;
                    }
                }
            }
        }
    }

    double computeElapsedFraction(
        LocalTime startTime,
        LocalTime endTime,
        LocalTime currentTime,
        Integer intervalMinutes,
        boolean manualTrigger
    ) {
        if (startTime == null || endTime == null) {
            return 1.0;
        }
        long windowSeconds = Duration.between(startTime, endTime).getSeconds();
        if (windowSeconds <= 0) {
            return 1.0;
        }
        int intervalSec = (intervalMinutes != null && intervalMinutes > 0 ? intervalMinutes : 30) * 60;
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

    private boolean isEligibleForAutoDischarge(IpAdmission a, int minStayHours, LocalDateTime now) {
        if (a == null || !"ADMITTED".equalsIgnoreCase(a.getStatus()) || !"SYSTEM".equalsIgnoreCase(a.getDataSource())) {
            return false;
        }
        if (a.getExpectedDischargeAt() != null) {
            return !now.isBefore(a.getExpectedDischargeAt());
        }
        if (a.getAdmitDateTime() == null) return false;
        return Duration.between(a.getAdmitDateTime(), now).toHours() >= minStayHours;
    }

    private BedStats loadBedStats() {
        Set<String> activeWards = wardRepository.findAllByOrderByWardNameAsc().stream()
            .filter(IpWard::isActive)
            .map(w -> w.getWardName().trim().toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());

        List<WardBed> operationalBeds = wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc().stream()
            .filter(b -> b.getWardName() != null && activeWards.contains(b.getWardName().trim().toLowerCase(Locale.ROOT)))
            .filter(b -> !"MAINTENANCE".equalsIgnoreCase(b.getStatus()))
            .toList();

        long occupied = operationalBeds.stream().filter(b -> "OCCUPIED".equalsIgnoreCase(b.getStatus())).count();
        long available = operationalBeds.stream().filter(b -> "AVAILABLE".equalsIgnoreCase(b.getStatus())).count();
        return new BedStats(operationalBeds.size(), occupied, available);
    }

    boolean isDueForAutoRun(IpAutoSchedule schedule, LocalDateTime now) {
        if (!schedule.isEnabled()) return false;
        Set<String> allowedDays = parseActiveDays(schedule.getActiveDays());
        if (!allowedDays.contains(now.getDayOfWeek().name())) return false;
        LocalTime t = now.toLocalTime();
        if (t.isBefore(schedule.getStartTime()) || t.isAfter(schedule.getEndTime())) return false;
        if (schedule.getLastRunAt() != null && schedule.getLastRunAt().toLocalDate().equals(now.toLocalDate())) {
            long minsSinceLast = Duration.between(schedule.getLastRunAt(), now).toMinutes();
            int interval = schedule.getIntervalMinutes() != null ? schedule.getIntervalMinutes() : 30;
            if (minsSinceLast < interval) return false;
        }
        return true;
    }

    private void applyRequest(IpAutoSchedule s, IpAutoScheduleRequest r) {
        if (!r.endTime().isAfter(r.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (!ALLOWED_OCCUPANCY_TARGETS.contains(r.minOccupancyPercent())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Minimum occupancy percent must be 75, 80, 85, or 90"
            );
        }
        Set<String> days = new LinkedHashSet<>();
        for (String d : r.activeDays()) {
            String up = d == null ? "" : d.trim().toUpperCase(Locale.ROOT);
            if (!VALID_DAYS.contains(up)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid active day: " + d);
            }
            days.add(up);
        }

        s.setName(r.name().trim());
        s.setStartTime(r.startTime());
        s.setEndTime(r.endTime());
        s.setIntervalMinutes(r.intervalMinutes());
        s.setActiveDays(String.join(",", days));
        s.setMinOccupancyPercent(r.minOccupancyPercent());
        s.setAutoDischargeEnabled(r.autoDischargeEnabled() == null || r.autoDischargeEnabled());
        s.setMinStayHours(r.minStayHours() != null ? r.minStayHours() : 24);
        s.setMaxAdmissionsPerRun(r.maxAdmissionsPerRun());
        s.setMaxDischargesPerRun(r.maxDischargesPerRun());
        s.setCreateDischargeSummary(r.createDischargeSummary() == null || r.createDischargeSummary());
        s.setSpreadAcrossDepartments(r.spreadAcrossDepartments() == null || r.spreadAcrossDepartments());
        if (r.preferredDepartments() != null && !r.preferredDepartments().isEmpty()) {
            s.setPreferredDepartmentsCsv(
                r.preferredDepartments().stream()
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(str -> !str.isEmpty())
                    .collect(Collectors.joining(","))
            );
        } else {
            s.setPreferredDepartmentsCsv(null);
        }
        s.setEnabled(r.enabled() == null || r.enabled());
        s.getItems().clear();
        if (r.items() != null) {
            Map<String, IpAutoScheduleItem> dedup = new LinkedHashMap<>();
            for (DepartmentTargetRequest itemReq : r.items()) {
                if (itemReq == null || itemReq.department() == null || itemReq.department().isBlank()) continue;
                int m = Math.max(0, Math.min(500, itemReq.maleTarget()));
                int f = Math.max(0, Math.min(500, itemReq.femaleTarget()));
                if (m + f <= 0) continue;
                String deptName = itemReq.department().trim();
                IpAutoScheduleItem item = new IpAutoScheduleItem();
                item.setSchedule(s);
                item.setDepartment(deptName);
                item.setMaleTarget(m);
                item.setFemaleTarget(f);
                dedup.put(deptName.toLowerCase(Locale.ROOT), item);
            }
            s.getItems().addAll(dedup.values());
        }
    }

    private Set<String> parseActiveDays(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .map(s -> s.toUpperCase(Locale.ROOT))
            .filter(VALID_DAYS::contains)
            .collect(Collectors.toSet());
    }

    private Set<String> parseDeptFilter(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(s -> s.toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());
    }

    private String trimToMax(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
