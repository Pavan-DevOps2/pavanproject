package com.hospital.management.dto;

import java.time.LocalDateTime;

public record RoundAcknowledgeRequest(
    String acknowledgementNotes,
    Boolean createTask,
    String taskCategory,
    String taskTitle,
    String taskInstructions,
    String priority,
    LocalDateTime dueAt
) {}
