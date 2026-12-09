package com.hospital.management.controller;

import com.hospital.management.dto.LabCriticalNotifyRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabRejectSampleRequest;
import com.hospital.management.dto.LabResultEntryRequest;
import com.hospital.management.dto.LabVerifyTestRequest;
import com.hospital.management.service.LabOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/orders")
public class LabOrderController {
    private final LabOrderService service;

    public LabOrderController(LabOrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS')")
    public LabPageResponse<LabOrderResponse> list(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String billingStatus,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listByEncounter(encounterType, search, status, priority, billingStatus, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS')")
    public LabOrderResponse getOrder(@PathVariable Long id) {
        return service.getOrder(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'BILLING_OP', 'BILLING_IP')")
    public LabOrderResponse createOrder(@Valid @RequestBody LabOrderCreateRequest request) {
        return service.createOrder(request);
    }

    @PostMapping("/tests/{orderTestId}/collect")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY')")
    public LabOrderResponse collectSample(@PathVariable Long orderTestId) {
        return service.collectSample(orderTestId);
    }

    @PostMapping("/tests/{orderTestId}/results")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY')")
    public LabOrderResponse enterResults(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabResultEntryRequest request
    ) {
        return service.enterResults(orderTestId, request);
    }

    @PostMapping("/tests/{orderTestId}/verify")
    @PreAuthorize("hasAuthority('LAB_VERIFY')")
    public LabOrderResponse verifyTest(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabVerifyTestRequest request
    ) {
        return service.verifyTest(orderTestId, request);
    }

    @PostMapping("/tests/{orderTestId}/reject")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY')")
    public LabOrderResponse rejectSample(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabRejectSampleRequest request
    ) {
        return service.rejectSample(orderTestId, request);
    }

    @PostMapping("/tests/{orderTestId}/critical-notify")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY')")
    public LabOrderResponse recordCriticalNotification(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabCriticalNotifyRequest request
    ) {
        return service.recordCriticalNotification(orderTestId, request);
    }
}
