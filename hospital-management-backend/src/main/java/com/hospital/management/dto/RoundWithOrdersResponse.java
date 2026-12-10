package com.hospital.management.dto;

import java.util.List;

public record RoundWithOrdersResponse(
    IpRoundResponse round,
    List<MedicationOrderResponse> medicationOrders,
    IpDietOrderResponse dietOrder,
    List<NursingTaskResponse> nursingTasks,
    List<IpServiceOrderResponse> serviceOrders
) {}
