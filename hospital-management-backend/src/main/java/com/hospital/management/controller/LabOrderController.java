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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@RestController
@RequestMapping("/api/lab/orders")
public class LabOrderController {
    private final LabOrderService service;

    public LabOrderController(LabOrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION', 'NURSING_VIEW', 'NURSING_CARE')")
    public LabPageResponse<LabOrderResponse> list(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String billingStatus,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        String effectiveEncounter = isNurseOnlyReadAccess() ? "IP" : encounterType;
        return service.listByEncounter(effectiveEncounter, search, status, priority, billingStatus, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION', 'NURSING_VIEW', 'NURSING_CARE')")
    public LabOrderResponse getOrder(@PathVariable Long id) {
        LabOrderResponse resp = service.getOrder(id);
        if (isNurseOnlyReadAccess() && !"IP".equalsIgnoreCase(resp.encounterType())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nursing access is limited to IP lab orders.");
        }
        return resp;
    }

    private boolean isNurseOnlyReadAccess() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null || auth.getAuthorities().isEmpty()) {
            return false;
        }
        Set<String> broaderReadAuthorities = Set.of(
            "LAB_WORKBENCH", "LAB_VERIFY", "LAB_REPORTS", "BULK_OPERATIONS",
            "DOCTOR_WORKBENCH", "DOCTOR_ORDERS", "OP_CONSULTATION"
        );
        boolean hasBroader = auth.getAuthorities().stream()
            .anyMatch(a -> broaderReadAuthorities.contains(a.getAuthority()));
        if (hasBroader) return false;
        return auth.getAuthorities().stream()
            .anyMatch(a -> "NURSING_VIEW".equals(a.getAuthority()) || "NURSING_CARE".equals(a.getAuthority()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'BILLING_OP', 'BILLING_IP', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'OP_CONSULTATION')")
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
