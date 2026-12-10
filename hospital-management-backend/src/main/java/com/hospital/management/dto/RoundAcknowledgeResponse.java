package com.hospital.management.dto;

import java.util.List;

public record RoundAcknowledgeResponse(
    IpRoundResponse round,
    NursingTaskResponse createdTask,
    List<MedicationOrderResponse> syncedMedicationOrders
) {
    public RoundAcknowledgeResponse(IpRoundResponse round, NursingTaskResponse createdTask) {
        this(round, createdTask, List.of());
    }
}
