package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OtDtos.*;
import com.hospital.management.service.OtMasterService;
import com.hospital.management.service.OtWorkflowService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ot")
public class OtController {

    private final OtMasterService masterService;
    private final OtWorkflowService workflowService;

    public OtController(OtMasterService masterService, OtWorkflowService workflowService) {
        this.masterService = masterService;
        this.workflowService = workflowService;
    }

    // ---- Dashboard & Reports ----

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'OT_REPORTS')")
    public OtDashboardResponse getDashboard(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "ALL") String patientSource
    ) {
        return workflowService.getDashboard(date, patientSource);
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyAuthority('OT_REPORTS', 'OT_VIEW')")
    public OtReportResponse getReports(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) Long roomId,
        @RequestParam(defaultValue = "ALL") String patientSource
    ) {
        return workflowService.getReports(fromDate, toDate, roomId, patientSource);
    }

    // ---- Masters ----

    @GetMapping("/masters/rooms")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'OT_MASTERS', 'OT_REPORTS', 'DOCTOR_WORKBENCH')")
    public List<OtRoomResponse> listRooms(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listRooms(q, activeOnly);
    }

    @PostMapping("/masters/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtRoomResponse createRoom(@Valid @RequestBody OtRoomRequest request) {
        return masterService.createRoom(request);
    }

    @PutMapping("/masters/rooms/{id}")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtRoomResponse updateRoom(@PathVariable Long id, @Valid @RequestBody OtRoomRequest request) {
        return masterService.updateRoom(id, request);
    }

    @PatchMapping("/masters/rooms/{id}/status")
    @PreAuthorize("hasAnyAuthority('OT_MASTERS', 'OT_INTRAOP_NURSE', 'OT_SCHEDULE')")
    public OtRoomResponse updateRoomStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return masterService.updateRoomStatus(id, body.get("status"));
    }

    @PostMapping("/masters/rooms/{id}/toggle-active")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtRoomResponse toggleRoomActive(@PathVariable Long id) {
        return masterService.toggleRoomActive(id);
    }

    @GetMapping("/masters/procedures")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'OT_MASTERS', 'OT_REPORTS', 'DOCTOR_WORKBENCH', 'OP_CONSULTATION', 'DOCTOR_ORDERS', 'BILLING_TARIFF')")
    public List<OtProcedureResponse> listProcedures(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String specialty,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listProcedures(q, specialty, activeOnly);
    }

    @PostMapping("/masters/procedures")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtProcedureResponse createProcedure(@Valid @RequestBody OtProcedureRequest request) {
        return masterService.createProcedure(request);
    }

    @PutMapping("/masters/procedures/{id}")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtProcedureResponse updateProcedure(@PathVariable Long id, @Valid @RequestBody OtProcedureRequest request) {
        return masterService.updateProcedure(id, request);
    }

    @PostMapping("/masters/procedures/{id}/toggle-active")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtProcedureResponse toggleProcedureActive(@PathVariable Long id) {
        return masterService.toggleProcedureActive(id);
    }

    @PostMapping("/masters/procedures/sync-services")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public Map<String, Integer> syncProceduresToServices() {
        return Map.of("syncedCount", masterService.syncProceduresToServices());
    }

    @GetMapping("/masters/equipment")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_INTRAOP_NURSE', 'OT_MASTERS')")
    public List<OtEquipmentResponse> listEquipment(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listEquipment(q, category, activeOnly);
    }

    @PostMapping("/masters/equipment")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtEquipmentResponse createEquipment(@Valid @RequestBody OtEquipmentRequest request) {
        return masterService.createEquipment(request);
    }

    @PutMapping("/masters/equipment/{id}")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtEquipmentResponse updateEquipment(@PathVariable Long id, @Valid @RequestBody OtEquipmentRequest request) {
        return masterService.updateEquipment(id, request);
    }

    @PostMapping("/masters/equipment/{id}/toggle-active")
    @PreAuthorize("hasAuthority('OT_MASTERS')")
    public OtEquipmentResponse toggleEquipmentActive(@PathVariable Long id) {
        return masterService.toggleEquipmentActive(id);
    }

    // ---- Surgery Cases & Scheduling ----

    @GetMapping("/cases")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'OT_REPORTS', 'NURSING_VIEW', 'DOCTOR_WORKBENCH')")
    public LabPageResponse<OtSurgeryCaseSummary> listCases(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) Long roomId,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String encounterType,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return workflowService.listCases(q, fromDate, toDate, roomId, status, encounterType, patientSource, page, size);
    }

    @GetMapping("/cases/by-ipid/{ipid}")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH', 'IP_VIEW')")
    public List<OtSurgeryCaseSummary> listCasesByIpid(@PathVariable String ipid) {
        return workflowService.listCasesByIpid(ipid);
    }

    @GetMapping("/cases/{id}")
    @PreAuthorize("hasAnyAuthority('OT_VIEW', 'OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'OT_ANESTHESIA', 'OT_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public OtSurgeryCaseDetail getCaseDetail(@PathVariable Long id) {
        return workflowService.getCaseDetail(id);
    }

    @PostMapping("/cases")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('OT_SCHEDULE', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION')")
    public OtSurgeryCaseDetail createCase(@Valid @RequestBody OtCaseCreateRequest request) {
        return workflowService.createCase(request);
    }

    @PatchMapping("/cases/{id}/schedule")
    @PreAuthorize("hasAuthority('OT_SCHEDULE')")
    public OtSurgeryCaseDetail scheduleCase(@PathVariable Long id, @Valid @RequestBody OtCaseScheduleRequest request) {
        return workflowService.scheduleCase(id, request);
    }

    @PostMapping("/cases/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('OT_SCHEDULE', 'OT_SURGEON_NOTES')")
    public OtSurgeryCaseDetail cancelOrPostponeCase(@PathVariable Long id, @Valid @RequestBody OtCaseCancelRequest request) {
        return workflowService.cancelOrPostponeCase(id, request);
    }

    @PatchMapping("/cases/{id}/status")
    @PreAuthorize("hasAnyAuthority('OT_SCHEDULE', 'OT_PREOP_PAC', 'OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'OT_SURGEON_NOTES')")
    public OtSurgeryCaseDetail updateCaseStatus(@PathVariable Long id, @Valid @RequestBody OtCaseStatusRequest request) {
        return workflowService.updateCaseStatus(id, request);
    }

    // ---- Clinical Sections ----

    @PutMapping("/cases/{id}/pac")
    @PreAuthorize("hasAnyAuthority('OT_PREOP_PAC', 'OT_ANESTHESIA')")
    public OtSurgeryCaseDetail savePacAssessment(@PathVariable Long id, @Valid @RequestBody OtPacRequest request) {
        return workflowService.savePacAssessment(id, request);
    }

    @PutMapping("/cases/{id}/preop-clearance")
    @PreAuthorize("hasAnyAuthority('OT_PREOP_PAC', 'NURSING_CARE', 'OT_INTRAOP_NURSE')")
    public OtSurgeryCaseDetail savePreopClearance(@PathVariable Long id, @Valid @RequestBody OtPreopClearanceRequest request) {
        return workflowService.savePreopClearance(id, request);
    }

    @PutMapping("/cases/{id}/who-checklist")
    @PreAuthorize("hasAnyAuthority('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'OT_SURGEON_NOTES')")
    public OtSurgeryCaseDetail saveWhoChecklist(@PathVariable Long id, @Valid @RequestBody OtWhoChecklistRequest request) {
        return workflowService.saveWhoChecklist(id, request);
    }

    @PutMapping("/cases/{id}/anesthesia")
    @PreAuthorize("hasAnyAuthority('OT_ANESTHESIA', 'OT_INTRAOP_NURSE')")
    public OtSurgeryCaseDetail saveAnesthesiaRecord(@PathVariable Long id, @Valid @RequestBody OtAnesthesiaRequest request) {
        return workflowService.saveAnesthesiaRecord(id, request);
    }

    @PutMapping("/cases/{id}/operative-note")
    @PreAuthorize("hasAnyAuthority('OT_SURGEON_NOTES', 'DOCTOR_WORKBENCH')")
    public OtSurgeryCaseDetail saveOperativeNote(@PathVariable Long id, @Valid @RequestBody OtOperativeNoteRequest request) {
        return workflowService.saveOperativeNote(id, request);
    }

    @PutMapping("/cases/{id}/pacu")
    @PreAuthorize("hasAnyAuthority('OT_ANESTHESIA', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES')")
    public OtSurgeryCaseDetail savePacuRecovery(@PathVariable Long id, @Valid @RequestBody OtPacuRequest request) {
        return workflowService.savePacuRecovery(id, request);
    }

    // ---- Consumables & Billing ----

    @PostMapping("/cases/{id}/consumables")
    @PreAuthorize("hasAnyAuthority('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'PHARMACY_DISPENSE')")
    public OtSurgeryCaseDetail addConsumable(@PathVariable Long id, @Valid @RequestBody OtConsumableRequest request) {
        return workflowService.addConsumable(id, request);
    }

    @PostMapping("/cases/{id}/post-billing")
    @PreAuthorize("hasAnyAuthority('OT_SCHEDULE', 'OT_INTRAOP_NURSE', 'BILLING_IP', 'BILLING_OP')")
    public OtBillingPostResponse postBilling(@PathVariable Long id, @RequestBody(required = false) OtBillingPostRequest request) {
        return workflowService.postBilling(id, request);
    }
}
