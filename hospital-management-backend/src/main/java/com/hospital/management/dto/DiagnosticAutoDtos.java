package com.hospital.management.dto;

import com.hospital.management.entity.DiagnosticAutoRunLog;
import com.hospital.management.entity.DiagnosticAutoSchedule;
import com.hospital.management.entity.DiagnosticAutoScheduleItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

public final class DiagnosticAutoDtos {
    private DiagnosticAutoDtos() {}

    public record ItemTargetRequest(
        @NotNull(message = "Investigation ID is required") Long itemId,
        String itemName,
        @Min(0) @Max(500) int maleTarget,
        @Min(0) @Max(500) int femaleTarget
    ) {
        public int totalTarget() {
            return maleTarget + femaleTarget;
        }
    }

    public record ItemTargetResponse(
        Long id,
        Long itemId,
        String itemName,
        int maleTarget,
        int femaleTarget,
        int totalTarget
    ) {
        public static ItemTargetResponse from(DiagnosticAutoScheduleItem item) {
            return new ItemTargetResponse(
                item.getId(),
                item.getItemId(),
                item.getItemName(),
                item.getMaleTarget(),
                item.getFemaleTarget(),
                item.totalTarget()
            );
        }
    }

    public record DiagnosticAutoScheduleRequest(
        @NotBlank(message = "Schedule name is required") String name,
        @NotBlank(message = "Diagnostic type is required") String diagnosticType,
        @NotBlank(message = "Encounter type is required") String encounterType,
        String sourceFilter,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @NotNull @Min(1) @Max(720) Integer intervalMinutes,
        @NotEmpty(message = "Select at least one active day") List<String> activeDays,
        @Min(1) @Max(100) Integer targetCoveragePercent,
        @Min(1) @Max(200) Integer minOrdersPerRun,
        @NotNull @Min(1) @Max(200) Integer maxOrdersPerRun,
        Boolean spreadAcrossItems,
        String pickMode,
        @Min(1) @Max(20) Integer minItemsPerOrder,
        @Min(1) @Max(20) Integer maxItemsPerOrder,
        List<Long> itemIds,
        Boolean skipExisting,
        String enteredOrPerformedBy,
        String verifiedBy,
        Boolean enabled,
        List<@Valid ItemTargetRequest> items
    ) {}

    public record DiagnosticAutoScheduleResponse(
        Long id,
        String name,
        String diagnosticType,
        String encounterType,
        String sourceFilter,
        LocalTime startTime,
        LocalTime endTime,
        Integer intervalMinutes,
        List<String> activeDays,
        Integer targetCoveragePercent,
        Integer minOrdersPerRun,
        Integer maxOrdersPerRun,
        boolean spreadAcrossItems,
        String pickMode,
        Integer minItemsPerOrder,
        Integer maxItemsPerOrder,
        List<Long> itemIds,
        boolean skipExisting,
        String enteredOrPerformedBy,
        String verifiedBy,
        boolean enabled,
        LocalDateTime lastRunAt,
        String createdBy,
        LocalDateTime updatedAt,
        int totalDailyTarget,
        List<ItemTargetResponse> items
    ) {
        public static DiagnosticAutoScheduleResponse from(DiagnosticAutoSchedule s) {
            List<String> days = s.getActiveDays() == null || s.getActiveDays().isBlank()
                ? List.of()
                : List.of(s.getActiveDays().split(","));
            List<Long> ids = s.getItemIdsCsv() == null || s.getItemIdsCsv().isBlank()
                ? List.of()
                : Arrays.stream(s.getItemIdsCsv().split(","))
                    .map(String::trim)
                    .filter(str -> !str.isEmpty())
                    .map(Long::parseLong)
                    .toList();
            List<ItemTargetResponse> itemDtos = s.getItems() == null
                ? List.of()
                : s.getItems().stream().map(ItemTargetResponse::from).toList();
            int totalTarget = itemDtos.stream().mapToInt(ItemTargetResponse::totalTarget).sum();
            int maxOrders = s.getMaxOrdersPerRun() != null && s.getMaxOrdersPerRun() > 0 ? s.getMaxOrdersPerRun() : 15;
            int minOrders = s.getMinOrdersPerRun() != null && s.getMinOrdersPerRun() > 0
                ? Math.min(maxOrders, s.getMinOrdersPerRun())
                : Math.max(1, (int) Math.round(maxOrders * 0.6));
            return new DiagnosticAutoScheduleResponse(
                s.getId(),
                s.getName(),
                s.getDiagnosticType(),
                s.getEncounterType(),
                s.getSourceFilter(),
                s.getStartTime(),
                s.getEndTime(),
                s.getIntervalMinutes(),
                days,
                s.getTargetCoveragePercent(),
                minOrders,
                maxOrders,
                s.isSpreadAcrossItems(),
                s.getPickMode(),
                s.getMinItemsPerOrder(),
                s.getMaxItemsPerOrder(),
                ids,
                s.isSkipExisting(),
                s.getEnteredOrPerformedBy(),
                s.getVerifiedBy(),
                s.isEnabled(),
                s.getLastRunAt(),
                s.getCreatedBy(),
                s.getUpdatedAt(),
                totalTarget,
                itemDtos
            );
        }
    }

    public record InvestigationProgressDto(
        Long itemId,
        String itemName,
        int dailyTarget,
        int maleTarget,
        int femaleTarget,
        long actualToday,
        long systemToday,
        long totalToday,
        long remainingGap
    ) {}

    public record ScheduleProgressResponse(
        Long scheduleId,
        String scheduleName,
        String diagnosticType,
        String encounterType,
        LocalDate date,
        int totalDailyTarget,
        long totalActualToday,
        long totalSystemToday,
        long totalOrderedToday,
        long totalRemainingGap,
        List<InvestigationProgressDto> investigations
    ) {}

    public record DiagnosticAutoRunLogResponse(
        Long id,
        Long scheduleId,
        String scheduleName,
        String diagnosticType,
        String encounterType,
        LocalDateTime runAt,
        String triggerType,
        int ordersCreated,
        int itemsReported,
        String status,
        String summaryText,
        String errorMessage
    ) {
        public static DiagnosticAutoRunLogResponse from(DiagnosticAutoRunLog l) {
            return new DiagnosticAutoRunLogResponse(
                l.getId(),
                l.getScheduleId(),
                l.getScheduleName(),
                l.getDiagnosticType(),
                l.getEncounterType(),
                l.getRunAt(),
                l.getTriggerType(),
                l.getOrdersCreated(),
                l.getItemsReported(),
                l.getStatus(),
                l.getSummaryText(),
                l.getErrorMessage()
            );
        }
    }
}
