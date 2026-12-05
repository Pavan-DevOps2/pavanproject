package com.hospital.management.controller;

import com.hospital.management.dto.MedicationOrderRequest;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.NursingCarePlanRequest;
import com.hospital.management.dto.NursingCarePlanResponse;
import com.hospital.management.dto.NursingDashboardResponse;
import com.hospital.management.dto.NursingTaskRequest;
import com.hospital.management.dto.NursingTaskResponse;
import com.hospital.management.dto.NursingVitalsRequest;
import com.hospital.management.dto.NursingVitalsResponse;
import com.hospital.management.dto.ShiftHandoverResponse;
import com.hospital.management.service.NursingStationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/nursing")
public class NursingStationController {

    private final NursingStationService nursingService;

    public NursingStationController(NursingStationService nursingService) {
        this.nursingService = nursingService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS')")
    public NursingDashboardResponse dashboard(@RequestParam(required = false) String wardName) {
        return nursingService.getDashboard(wardName);
    }

    // ---- Care Plans & Tasks ----

    @GetMapping("/care-plans")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE')")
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
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE')")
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
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_MAR')")
    public List<MedicationOrderResponse> listMedOrders(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return nursingService.listMedicationOrders(ipid, wardName, status);
    }

    @PostMapping("/medications/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('NURSING_MAR')")
    public MedicationOrderResponse createMedOrder(@Valid @RequestBody MedicationOrderRequest request) {
        return nursingService.createMedicationOrder(request);
    }

    @PatchMapping("/medications/orders/{id}/status")
    @PreAuthorize("hasAuthority('NURSING_MAR')")
    public MedicationOrderResponse updateMedOrderStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return nursingService.updateMedicationOrderStatus(id, body.get("status"));
    }

    @GetMapping("/medications/mar")
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_MAR')")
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
    @PreAuthorize("hasAnyAuthority('NURSING_VIEW', 'NURSING_CARE')")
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
}
