package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record NursingTaskRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    Long carePlanId,
    String taskCategory,
    @NotBlank(message = "Task title is required")
    String title,
    String instructions,
    String priority,
    String frequency,
    LocalDateTime dueAt,
    String assignedNurse,
    Long sourceRoundId,
    String orderedByDoctor
) {
    public NursingTaskRequest(
        String ipid,
        Long carePlanId,
        String taskCategory,
        String title,
        String instructions,
        String priority,
        String frequency,
        LocalDateTime dueAt,
        String assignedNurse
    ) {
        this(ipid, carePlanId, taskCategory, title, instructions, priority, frequency, dueAt, assignedNurse, null, null);
    }
}
