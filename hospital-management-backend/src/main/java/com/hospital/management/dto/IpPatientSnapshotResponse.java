package com.hospital.management.dto;

import java.util.List;

public record IpPatientSnapshotResponse(
    IpAdmissionResponse admission,
    List<IpRoundResponse> rounds,
    IpDietOrderResponse activeDiet,
    List<IpDietOrderResponse> dietHistory,
    List<IpDietMealLogResponse> todayMeals,
    List<MedicationOrderResponse> medicationOrders,
    List<MedicationOrderResponse.MarLogItem> todayMar,
    List<NursingCarePlanResponse> carePlans,
    List<NursingTaskResponse> tasks,
    List<IpServiceOrderResponse> serviceOrders,
    List<NursingVitalsResponse> vitals,
    FluidBalanceSummary fluidBalance24h,
    List<LabOrderResponse> labOrders,
    List<RadiologyDtos.OrderResponse> radiologyOrders,
    List<BloodBankDtos.BloodRequestResponse> bloodRequests,
    IpDischargeSummaryResponse dischargeSummary
) {
    public record FluidBalanceSummary(
        int totalIntakeMl,
        int totalOutputMl,
        int netBalanceMl,
        int entriesCount
    ) {}
}
