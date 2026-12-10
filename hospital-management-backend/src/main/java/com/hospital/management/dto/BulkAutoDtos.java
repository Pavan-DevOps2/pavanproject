package com.hospital.management.dto;

import com.hospital.management.entity.BulkAutoRunLog;
import com.hospital.management.entity.BulkAutoSchedule;
import com.hospital.management.entity.BulkAutoScheduleItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class BulkAutoDtos {
    private BulkAutoDtos() {}

    public record ScheduleItemRequest(
        @NotBlank(message = "Specialization is required") String specialization,
        @Min(0) @Max(500) int newMaleTarget,
        @Min(0) @Max(500) int newFemaleTarget,
        @Min(0) @Max(500) int oldMaleTarget,
        @Min(0) @Max(500) int oldFemaleTarget
    ) {
        public int totalTarget() {
            return newMaleTarget + newFemaleTarget + oldMaleTarget + oldFemaleTarget;
        }
    }

    public record ScheduleRequest(
        @NotBlank(message = "Schedule name is required") String name,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @NotNull @Min(1) @Max(720) Integer intervalMinutes,
        @NotEmpty(message = "Select at least one active day") List<String> activeDays,
        @Min(1) @Max(200) Integer minUnitsPerRun,
        @NotNull @Min(1) @Max(200) Integer maxUnitsPerRun,
        Boolean spreadAcrossDepartments,
        @Min(0) @Max(100) Integer minOldPercent,
        Boolean enabled,
        @NotEmpty(message = "Add at least one department target") List<@Valid ScheduleItemRequest> items
    ) {}

    public record ScheduleItemResponse(
        Long id,
        String specialization,
        int newMaleTarget,
        int newFemaleTarget,
        int oldMaleTarget,
        int oldFemaleTarget,
        int totalTarget
    ) {
        public static ScheduleItemResponse from(BulkAutoScheduleItem item) {
            return new ScheduleItemResponse(
                item.getId(),
                item.getSpecialization(),
                item.getNewMaleTarget(),
                item.getNewFemaleTarget(),
                item.getOldMaleTarget(),
                item.getOldFemaleTarget(),
                item.totalTarget()
            );
        }
    }

    public record ScheduleResponse(
        Long id,
        String name,
        LocalTime startTime,
        LocalTime endTime,
        Integer intervalMinutes,
        List<String> activeDays,
        Integer minUnitsPerRun,
        Integer maxUnitsPerRun,
        boolean spreadAcrossDepartments,
        Integer minOldPercent,
        boolean enabled,
        LocalDateTime lastRunAt,
        String createdBy,
        LocalDateTime updatedAt,
        int totalDailyTarget,
        List<ScheduleItemResponse> items
    ) {
        public static ScheduleResponse from(BulkAutoSchedule s) {
            List<String> days = s.getActiveDays() == null || s.getActiveDays().isBlank()
                ? List.of()
                : List.of(s.getActiveDays().split(","));
            List<ScheduleItemResponse> itemDtos = s.getItems().stream()
                .map(ScheduleItemResponse::from)
                .toList();
            int totalTarget = itemDtos.stream().mapToInt(ScheduleItemResponse::totalTarget).sum();
            int maxUnits = s.getMaxUnitsPerRun() != null && s.getMaxUnitsPerRun() > 0 ? s.getMaxUnitsPerRun() : 20;
            int minUnits = s.getMinUnitsPerRun() != null && s.getMinUnitsPerRun() > 0
                ? Math.min(maxUnits, s.getMinUnitsPerRun())
                : Math.max(1, (int) Math.round(maxUnits * 0.6));
            return new ScheduleResponse(
                s.getId(),
                s.getName(),
                s.getStartTime(),
                s.getEndTime(),
                s.getIntervalMinutes(),
                days,
                minUnits,
                maxUnits,
                s.isSpreadAcrossDepartments(),
                s.getMinOldPercent() != null ? s.getMinOldPercent() : 25,
                s.isEnabled(),
                s.getLastRunAt(),
                s.getCreatedBy(),
                s.getUpdatedAt(),
                totalTarget,
                itemDtos
            );
        }
    }

    public record DepartmentProgressDto(
        String specialization,
        int dailyTarget,
        long actualToday,
        long systemToday,
        long totalToday,
        long remainingGap
    ) {}

    public record ScheduleProgressResponse(
        Long scheduleId,
        String scheduleName,
        LocalDate date,
        int totalDailyTarget,
        long totalActualToday,
        long totalSystemToday,
        long totalRegisteredToday,
        long totalRemainingGap,
        List<DepartmentProgressDto> departments
    ) {}

    public record RunLogResponse(
        Long id,
        Long scheduleId,
        String scheduleName,
        LocalDateTime runAt,
        String triggerType,
        int generatedTotal,
        int newCount,
        int oldCount,
        String status,
        String summaryText,
        String errorMessage
    ) {
        public static RunLogResponse from(BulkAutoRunLog l) {
            return new RunLogResponse(
                l.getId(),
                l.getScheduleId(),
                l.getScheduleName(),
                l.getRunAt(),
                l.getTriggerType(),
                l.getGeneratedTotal(),
                l.getNewCount(),
                l.getOldCount(),
                l.getStatus(),
                l.getSummaryText(),
                l.getErrorMessage()
            );
        }
    }
}
