package com.hospital.management.controller;

import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpPatientSnapshotResponse;
import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanRequest;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingDashboardResponse;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.Phase4Dtos.*;
import com.hospital.management.dto.RoundAcknowledgeRequest;
import com.hospital.management.dto.RoundAcknowledgeResponse;
import com.hospital.management.dto.ShiftHandoverResponse;
import com.hospital.management.service.DoctorWorkbenchService;
import com.hospital.management.service.NursingStationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/nursing")
public class NursingStationController {

    private final NursingStationService nursingService;
    private ObjectProvider<DoctorWorkbenchService> doctorWorkbenchServiceProvider;

    public NursingStationController(NursingStationService nursingService) {
        this.nursingService = nursingService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setDoctorWorkbenchServiceProvider(ObjectProvider<DoctorWorkbenchService> provider) {
        this.doctorWorkbenchServiceProvider = provider;
    }

    @GetMapping("/patients/{ipid}/kardex")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR')")
    public IpPatientSnapshotResponse getPatientKardex(@PathVariable String ipid) {
        DoctorWorkbenchService svc = doctorWorkbenchServiceProvider != null ? doctorWorkbenchServiceProvider.getIfAvailable() : null;
        if (svc == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Kardex service unavailable");
        }
        return svc.getPatientSnapshot(ipid);
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS')")
    public NursingDashboardResponse dashboard(@RequestParam(required = false) String wardName) {
        return nursingService.getDashboard(wardName);
    }

    // ---- Care Plans & Tasks ----

    @GetMapping("/care-plans")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<NursingCarePlanResponse> listCarePlans(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listCarePlans(ipid, wardName, status);
    }

    @PostMapping("/care-plans")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingCarePlanResponse createCarePlan(@Valid @RequestBody NursingCarePlanRequest request) {
        return nursingService.createCarePlan(request);
    }

    @PatchMapping("/care-plans/{id}/status")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingCarePlanResponse updateCarePlanStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.updateCarePlanStatus(id, body.get("status"));
    }

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<NursingTaskResponse> listTasks(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listTasks(ipid, wardName, status);
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingTaskResponse createTask(@Valid @RequestBody NursingTaskRequest request) {
        return nursingService.createTask(request);
    }

    @PatchMapping("/tasks/{id}/status")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingTaskResponse updateTaskStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.updateTaskStatus(id, body.get("status"), body.get("completionNotes"));
    }

    // ---- Medication Administration (MAR) ----

    @GetMapping("/medications/orders")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_MAR', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS')")
    public List<MedicationOrderResponse> listMedOrders(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listMedicationOrders(ipid, wardName, status);
    }

    @PostMapping("/medications/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('NURSING_MAR', 'DOCTOR_ORDERS')")
    public MedicationOrderResponse createMedOrder(@Valid @RequestBody MedicationOrderRequest request) {
        return nursingService.createMedicationOrder(request);
    }

    @PatchMapping("/medications/orders/{id}/status")
    @PreAuthorize("hasAnyAuthority('NURSING_MAR', 'DOCTOR_ORDERS')")
    public MedicationOrderResponse updateMedOrderStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.updateMedicationOrderStatus(id, body.get("status"));
    }

    @GetMapping("/medications/mar")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_MAR', 'DOCTOR_WORKBENCH')")
    public List<MedicationOrderResponse.MarLogItem> getMarSchedule(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName
    ) {
        return nursingService.getOrGenerateMarSchedule(date, ipid, wardName);
    }

    @PostMapping("/medications/mar/{slotId}/record")
    @PreAuthorize("hasAuthority('NURSING_MAR')")
    public MedicationOrderResponse.MarLogItem recordMarAction(
        @PathVariable Long slotId,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.recordMarAction(slotId, body.get("actionStatus"), body.get("doseGiven"), body.get("notes"));
    }

    @PostMapping("/medications/orders/{orderId}/prn")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_MAR')")
    public MedicationOrderResponse.MarLogItem recordPrnDose(
        @PathVariable Long orderId,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.recordPrnDose(orderId, body.get("doseGiven"), body.get("notes"));
    }

    // ---- Vitals Monitoring ----

    @GetMapping("/vitals")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<NursingVitalsResponse> listVitals(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String alertFlag
    ) {
        return nursingService.listVitals(ipid, wardName, alertFlag);
    }

    @PostMapping("/vitals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingVitalsResponse recordVitals(@Valid @RequestBody NursingVitalsRequest request) {
        return nursingService.recordVitals(request);
    }

    // ---- Handover & Shift Reports ----

    @GetMapping("/handovers")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'NURSING_REPORTS')")
    public List<ShiftHandoverResponse> listHandovers(
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listHandovers(wardName, status);
    }

    @PostMapping("/handovers/generate")
    @PreAuthorize("hasAnyAuthority('NURSING_CARE', 'NURSING_REPORTS')")
    public ShiftHandoverResponse generateOrGetHandover(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate shiftDate,
        @RequestParam(defaultValue = "MORNING") String shiftType,
        @RequestParam String wardName
    ) {
        return nursingService.generateOrGetHandover(shiftDate, shiftType, wardName);
    }

    @PutMapping("/handovers/{id}")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public ShiftHandoverResponse updateHandover(
        @PathVariable Long id,
        @RequestBody ShiftHandoverResponse.HandoverUpdateRequest request
    ) {
        return nursingService.updateHandover(id, request);
    }

    @PostMapping("/handovers/{id}/submit")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public ShiftHandoverResponse submitHandover(@PathVariable Long id) {
        return nursingService.submitHandover(id);
    }

    @PostMapping("/handovers/{id}/acknowledge")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public ShiftHandoverResponse acknowledgeHandover(@PathVariable Long id) {
        return nursingService.acknowledgeHandover(id);
    }

    // ---- Closed-Loop Doctor Order Acknowledgements ----

    @PostMapping("/rounds/{roundId}/acknowledge")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public RoundAcknowledgeResponse acknowledgeRound(
        @PathVariable Long roundId,
        @RequestBody(required = false) RoundAcknowledgeRequest request
    ) {
        return nursingService.acknowledgeRound(roundId, request);
    }

    @PostMapping("/diet-orders/{dietId}/acknowledge")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public IpDietOrderResponse acknowledgeDietOrder(@PathVariable Long dietId) {
        return nursingService.acknowledgeDietOrder(dietId);
    }

    // ---- Phase 4: 24h Fluid Balance, DAR Notes, Invasive Lines, Safety Profile & Discharge Clearance ----

    @GetMapping("/vitals/fluid-balance/{ipid}")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public IpPatientSnapshotResponse.FluidBalanceSummary getFluidBalance24h(@PathVariable String ipid) {
        return nursingService.getFluidBalance24h(ipid);
    }

    @GetMapping("/progress-notes")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<NursingProgressNoteResponse> listProgressNotes(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName
    ) {
        return nursingService.listProgressNotes(ipid, wardName);
    }

    @PostMapping("/progress-notes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingProgressNoteResponse createProgressNote(@RequestBody NursingProgressNoteRequest request) {
        return nursingService.createProgressNote(request);
    }

    @GetMapping("/lines")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<NursingLineResponse> listLines(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listLines(ipid, wardName, status);
    }

    @PostMapping("/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingLineResponse createLine(@RequestBody NursingLineRequest request) {
        return nursingService.createLine(request);
    }

    @PostMapping("/lines/{id}/remove")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public NursingLineResponse removeLine(
        @PathVariable Long id,
        @RequestBody(required = false) Map<String, String> body
    ) {
        return nursingService.removeLine(id, body != null ? body.get("notes") : null);
    }

    @PostMapping("/discharge-clearance/{ipid}")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public IpDischargeSummaryResponse completeDischargeClearance(
        @PathVariable String ipid,
        @RequestBody(required = false) NursingDischargeClearanceRequest request
    ) {
        return nursingService.completeNursingDischargeClearance(ipid, request);
    }

    @PatchMapping("/patients/{ipid}/safety-profile")
    @PreAuthorize("hasAuthority('NURSING_CARE')")
    public IpAdmissionResponse updateSafetyProfile(
        @PathVariable String ipid,
        @RequestBody SafetyProfileRequest request
    ) {
        DoctorWorkbenchService svc = doctorWorkbenchServiceProvider != null ? doctorWorkbenchServiceProvider.getIfAvailable() : null;
        if (svc == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Safety profile service unavailable");
        }
        return svc.updateSafetyProfile(ipid, request);
    }
}
