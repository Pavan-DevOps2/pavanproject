package com.hospital.management.dto;

import com.hospital.management.entity.IpAutoRunLog;
import com.hospital.management.entity.IpAutoSchedule;
import com.hospital.management.entity.IpAutoScheduleItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

public final class IpAutoDtos {
    private IpAutoDtos() {}

    public record DepartmentTargetRequest(
        @NotBlank(message = "Department is required") String department,
        @Min(0) @Max(500) int maleTarget,
        @Min(0) @Max(500) int femaleTarget
    ) {}

    public record DepartmentTargetResponse(
        Long id,
        String department,
        int maleTarget,
        int femaleTarget,
        int totalTarget
    ) {
        public static DepartmentTargetResponse from(IpAutoScheduleItem item) {
            return new DepartmentTargetResponse(
                item.getId(),
                item.getDepartment(),
                item.getMaleTarget(),
                item.getFemaleTarget(),
                item.totalTarget()
            );
        }
    }

    public record IpAutoScheduleRequest(
        @NotBlank(message = "Schedule name is required") String name,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @NotNull @Min(1) @Max(720) Integer intervalMinutes,
        @NotEmpty(message = "Select at least one active day") List<String> activeDays,
        @NotNull Integer minOccupancyPercent,
        Boolean autoDischargeEnabled,
        @Min(1) @Max(720) Integer minStayHours,
        @NotNull @Min(1) @Max(200) Integer maxAdmissionsPerRun,
        @NotNull @Min(0) @Max(200) Integer maxDischargesPerRun,
        Boolean createDischargeSummary,
        Boolean spreadAcrossDepartments,
        List<String> preferredDepartments,
        Boolean enabled,
        List<@Valid DepartmentTargetRequest> items
    ) {
        public IpAutoScheduleRequest(
            String name,
            LocalTime startTime,
            LocalTime endTime,
            Integer intervalMinutes,
            List<String> activeDays,
            Integer minOccupancyPercent,
            Boolean autoDischargeEnabled,
            Integer minStayHours,
            Integer maxAdmissionsPerRun,
            Integer maxDischargesPerRun,
            Boolean createDischargeSummary,
            Boolean spreadAcrossDepartments,
            List<String> preferredDepartments,
            Boolean enabled
        ) {
            this(
                name,
                startTime,
                endTime,
                intervalMinutes,
                activeDays,
                minOccupancyPercent,
                autoDischargeEnabled,
                minStayHours,
                maxAdmissionsPerRun,
                maxDischargesPerRun,
                createDischargeSummary,
                spreadAcrossDepartments,
                preferredDepartments,
                enabled,
                List.of()
            );
        }
    }

    public record IpAutoScheduleResponse(
        Long id,
        String name,
        LocalTime startTime,
        LocalTime endTime,
        Integer intervalMinutes,
        List<String> activeDays,
        Integer minOccupancyPercent,
        boolean autoDischargeEnabled,
        Integer minStayHours,
        Integer maxAdmissionsPerRun,
        Integer maxDischargesPerRun,
        boolean createDischargeSummary,
        boolean spreadAcrossDepartments,
        List<String> preferredDepartments,
        boolean enabled,
        LocalDateTime lastRunAt,
        String createdBy,
        LocalDateTime updatedAt,
        int totalDailyTarget,
        List<DepartmentTargetResponse> items
    ) {
        public static IpAutoScheduleResponse from(IpAutoSchedule s) {
            List<String> days = s.getActiveDays() == null || s.getActiveDays().isBlank()
                ? List.of()
                : List.of(s.getActiveDays().split(","));
            List<String> depts = s.getPreferredDepartmentsCsv() == null || s.getPreferredDepartmentsCsv().isBlank()
                ? List.of()
                : Arrays.stream(s.getPreferredDepartmentsCsv().split(","))
                    .map(String::trim)
                    .filter(str -> !str.isEmpty())
                    .toList();
            List<DepartmentTargetResponse> itemDtos = s.getItems() == null
                ? List.of()
                : s.getItems().stream().map(DepartmentTargetResponse::from).toList();
            int totalTarget = itemDtos.stream().mapToInt(DepartmentTargetResponse::totalTarget).sum();
            return new IpAutoScheduleResponse(
                s.getId(),
                s.getName(),
                s.getStartTime(),
                s.getEndTime(),
                s.getIntervalMinutes(),
                days,
                s.getMinOccupancyPercent(),
                s.isAutoDischargeEnabled(),
                s.getMinStayHours(),
                s.getMaxAdmissionsPerRun(),
                s.getMaxDischargesPerRun(),
                s.isCreateDischargeSummary(),
                s.isSpreadAcrossDepartments(),
                depts,
                s.isEnabled(),
                s.getLastRunAt(),
                s.getCreatedBy(),
                s.getUpdatedAt(),
                totalTarget,
                itemDtos
            );
        }
    }

    public record IpOccupancySummaryResponse(
        long totalActiveBeds,
        long occupiedBeds,
        long availableBeds,
        double currentOccupancyPct,
        long systemAdmittedCount,
        long actualAdmittedCount,
        long eligibleForDischargeCount
    ) {}

    public record IpAutoRunLogResponse(
        Long id,
        Long scheduleId,
        String scheduleName,
        LocalDateTime runAt,
        String triggerType,
        int targetOccupancyPct,
        long totalActiveBeds,
        long occupiedBefore,
        long occupiedAfter,
        double occupancyBeforePct,
        double occupancyAfterPct,
        int daysProgressedCount,
        int dischargedCount,
        int admittedCount,
        String status,
        String summaryText,
        String errorMessage
    ) {
        public static IpAutoRunLogResponse from(IpAutoRunLog l) {
            return new IpAutoRunLogResponse(
                l.getId(),
                l.getScheduleId(),
                l.getScheduleName(),
                l.getRunAt(),
                l.getTriggerType(),
                l.getTargetOccupancyPct(),
                l.getTotalActiveBeds(),
                l.getOccupiedBefore(),
                l.getOccupiedAfter(),
                l.getOccupancyBeforePct(),
                l.getOccupancyAfterPct(),
                l.getDaysProgressedCount(),
                l.getDischargedCount(),
                l.getAdmittedCount(),
                l.getStatus(),
                l.getSummaryText(),
                l.getErrorMessage()
            );
        }
    }
}
