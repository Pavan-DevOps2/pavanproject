package com.hospital.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RoundWithOrdersRequest(
    LocalDateTime roundDateTime,
    String roundType,
    String doctorName,
    String severityFlag,
    String subjectiveFindings,
    String objectiveFindings,
    String assessment,
    String planAndAdvice,
    String medications,
    List<MedOrderInput> medicationOrders,
    DietOrderInput dietOrder,
    List<TaskInput> nursingTasks,
    List<ServiceOrderInput> serviceOrders
) {
    public record MedOrderInput(
        String drugName,
        String dose,
        String route,
        String frequency,
        String scheduleTimes,
        LocalDate startDate,
        LocalDate endDate,
        String instructions
    ) {}

    public record DietOrderInput(
        String dietType,
        Boolean npo,
        String allergiesAndRestrictions,
        Integer caloriesTarget,
        String instructions
    ) {}

    public record TaskInput(
        String taskCategory,
        String title,
        String instructions,
        String priority,
        String frequency,
        LocalDateTime dueAt
    ) {}

    public record ServiceOrderInput(
        Long serviceId,
        String serviceName,
        String categoryName,
        Integer quantity,
        String priority,
        Boolean postToBilling,
        String notes
    ) {}
}
