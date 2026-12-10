package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos.*;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.RadiologyMasterService;
import com.hospital.management.service.RadiologyOrderService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/radiology")
public class RadiologyController {

    private final RadiologyMasterService masterService;
    private final RadiologyOrderService orderService;

    public RadiologyController(
        RadiologyMasterService masterService,
        RadiologyOrderService orderService
    ) {
        this.masterService = masterService;
        this.orderService = orderService;
    }

    // ---- Dashboard ----

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_REPORTS')")
    public DashboardResponse getDashboard(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String encounterType,
        @RequestParam(defaultValue = "ALL") String patientSource
    ) {
        return orderService.getDashboard(
            fromDate,
            toDate,
            encounterType,
            SecurityUtils.resolveReportSource(patientSource)
        );
    }

    // ---- Masters ----

    @GetMapping("/modalities")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_MASTERS', 'RAD_REPORTS', 'BILLING_TARIFF')")
    public List<ModalityResponse> listModalities(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listModalities(q, activeOnly);
    }

    @PostMapping("/modalities")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public ModalityResponse createModality(@Valid @RequestBody ModalityRequest request) {
        return masterService.createModality(request);
    }

    @PutMapping("/modalities/{id}")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public ModalityResponse updateModality(
        @PathVariable Long id,
        @Valid @RequestBody ModalityRequest request
    ) {
        return masterService.updateModality(id, request);
    }

    @PostMapping("/modalities/{id}/toggle-status")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public ModalityResponse toggleModalityStatus(@PathVariable Long id) {
        return masterService.toggleModalityStatus(id);
    }

    @GetMapping("/studies")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_MASTERS', 'RAD_REPORTS', 'BILLING_TARIFF', 'DOCTOR_WORKBENCH', 'OP_CONSULTATION', 'DOCTOR_ORDERS')")
    public List<StudyResponse> listStudies(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String modalityType,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listStudies(q, modalityType, activeOnly);
    }

    @PostMapping("/studies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public StudyResponse createStudy(@Valid @RequestBody StudyRequest request) {
        return masterService.createStudy(request);
    }

    @PutMapping("/studies/{id}")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public StudyResponse updateStudy(
        @PathVariable Long id,
        @Valid @RequestBody StudyRequest request
    ) {
        return masterService.updateStudy(id, request);
    }

    @PostMapping("/studies/{id}/toggle-status")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public StudyResponse toggleStudyStatus(@PathVariable Long id) {
        return masterService.toggleStudyStatus(id);
    }

    @PostMapping("/studies/sync-services")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public Map<String, Integer> syncStudiesToServices() {
        return Map.of("syncedCount", masterService.syncStudiesToServices());
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_MASTERS', 'RAD_REPORTS')")
    public List<TemplateResponse> listTemplates(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String modalityType,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listTemplates(q, modalityType, activeOnly);
    }

    @PostMapping("/templates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public TemplateResponse createTemplate(@Valid @RequestBody TemplateRequest request) {
        return masterService.createTemplate(request);
    }

    @PutMapping("/templates/{id}")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public TemplateResponse updateTemplate(
        @PathVariable Long id,
        @Valid @RequestBody TemplateRequest request
    ) {
        return masterService.updateTemplate(id, request);
    }

    @PostMapping("/templates/{id}/toggle-status")
    @PreAuthorize("hasAuthority('RAD_MASTERS')")
    public TemplateResponse toggleTemplateStatus(@PathVariable Long id) {
        return masterService.toggleTemplateStatus(id);
    }

    // ---- Orders & Workflow ----

    @GetMapping("/orders")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_REPORTS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION', 'NURSING_VIEW', 'NURSING_CARE')")
    public LabPageResponse<OrderResponse> listOrders(
        @RequestParam(required = false) String encounterType,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String billingStatus,
        @RequestParam(required = false) String modalityType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "15") int size
    ) {
        return orderService.listOrders(
            encounterType, status, priority, billingStatus, modalityType, fromDate, toDate, q, page, size
        );
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyAuthority('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_REPORTS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION', 'NURSING_VIEW', 'NURSING_CARE')")
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('RAD_WORKBENCH', 'RAD_VERIFY', 'IP_DIET_SERVICES', 'BILLING_OP', 'BILLING_IP', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION')")
    public OrderResponse createOrder(@Valid @RequestBody OrderCreateRequest request) {
        return orderService.createOrder(request);
    }

    @PostMapping("/orders/items/{itemId}/schedule")
    @PreAuthorize("hasAnyAuthority('RAD_WORKBENCH', 'RAD_VERIFY')")
    public OrderResponse scheduleItem(
        @PathVariable Long itemId,
        @Valid @RequestBody ScheduleItemRequest request
    ) {
        return orderService.scheduleItem(itemId, request);
    }

    @PostMapping("/orders/items/{itemId}/scan-complete")
    @PreAuthorize("hasAnyAuthority('RAD_WORKBENCH', 'RAD_VERIFY')")
    public OrderResponse completeScan(
        @PathVariable Long itemId,
        @Valid @RequestBody ScanCompleteRequest request
    ) {
        return orderService.completeScan(itemId, request);
    }

    @PostMapping("/orders/items/{itemId}/report")
    @PreAuthorize("hasAnyAuthority('RAD_WORKBENCH', 'RAD_VERIFY')")
    public OrderResponse saveReport(
        @PathVariable Long itemId,
        @Valid @RequestBody ReportEntryRequest request
    ) {
        return orderService.saveReport(itemId, request);
    }

    @PostMapping("/orders/items/{itemId}/verify")
    @PreAuthorize("hasAuthority('RAD_VERIFY')")
    public OrderResponse verifyReport(
        @PathVariable Long itemId,
        @Valid @RequestBody VerifyReportRequest request
    ) {
        return orderService.verifyReport(itemId, request);
    }

    // ---- Reports ----

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyAuthority('RAD_REPORTS', 'RAD_VIEW', 'RAD_VERIFY')")
    public ReportSummaryResponse getReportSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String encounterType,
        @RequestParam(required = false) String modalityType,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "modality") String groupBy
    ) {
        return orderService.getReportSummary(
            fromDate,
            toDate,
            encounterType,
            modalityType,
            status,
            priority,
            SecurityUtils.resolveReportSource(patientSource),
            groupBy
        );
    }
}
