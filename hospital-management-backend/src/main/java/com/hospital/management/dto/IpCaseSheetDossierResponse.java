package com.hospital.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Complete chronological inpatient dossier used to render and export the
 * page-by-page Case Sheet (Admission Card -> Doctor Notes -> Nursing Notes ->
 * Investigations & Lab/Radiology/Blood Bank Reports -> Discharge Summary).
 */
public record IpCaseSheetDossierResponse(
    IpAdmissionResponse admission,
    String provisionalDiagnosis,
    Integer plannedStayDays,
    LocalDateTime expectedDischargeAt,
    List<IpTransferResponse> bedTransfers,
    List<DoctorDayGroup> doctorNotesByDate,
    List<NursingCarePlanResponse> nursingCarePlans,
    List<NursingDayGroup> nursingNotesByDate,
    List<IpDietOrderResponse> dietOrders,
    List<MedicationOrderResponse> medicationOrders,
    List<IpServiceOrderResponse> serviceOrders,
    List<InvestigationOrderItem> investigationsOrdered,
    List<LabOrderResponse> labReports,
    List<RadiologyDtos.OrderResponse> radiologyReports,
    BloodBankDossier bloodBankReports,
    IpDischargeSummaryResponse dischargeSummary
) {
    public record DoctorDayGroup(
        LocalDate date,
        List<IpRoundResponse> notes
    ) {}

    public record NursingDayGroup(
        LocalDate date,
        List<NursingVitalsResponse> vitalsAndShiftNotes,
        List<NursingTaskResponse> careTasks,
        List<MedicationOrderResponse.MarLogItem> marLogs
    ) {}

    public record InvestigationOrderItem(
        LocalDateTime orderedAt,
        String category,
        String orderCode,
        String itemName,
        String priority,
        String status,
        String clinicalIndication
    ) {}

    public record BloodBankDossier(
        List<BloodBankDtos.BloodRequestResponse> requests,
        List<BloodBankDtos.CrossmatchResponse> crossmatches,
        List<BloodBankDtos.BloodIssueResponse> issues,
        List<BloodBankDtos.TransfusionMonitorResponse> transfusions
    ) {}
}
