package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OpBillPaymentRequest;
import com.hospital.management.dto.OpBillRequest;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.PendingDiagnosticBillingItem;
import com.hospital.management.service.OpBillingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/billing/op/bills")
public class OpBillingController {
    private final OpBillingService service;

    public OpBillingController(OpBillingService service) {
        this.service = service;
    }

    @GetMapping("/pending-orders")
    @PreAuthorize("hasAnyAuthority('BILLING_OP', 'BILLING_REPORTS')")
    public List<PendingDiagnosticBillingItem> getPendingOrders(
        @RequestParam(required = false) String opid,
        @RequestParam(required = false) Long patientId
    ) {
        return service.getPendingDoctorOrders(opid, patientId);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BILLING_OP', 'BILLING_REPORTS')")
    public LabPageResponse<OpBillResponse> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listBills(search, status, fromDate, toDate, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('BILLING_OP', 'BILLING_REPORTS')")
    public OpBillResponse get(@PathVariable Long id) {
        return service.getBill(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BILLING_OP')")
    public OpBillResponse create(@Valid @RequestBody OpBillRequest request) {
        return service.createBill(request);
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('BILLING_OP')")
    public OpBillResponse collectPayment(
        @PathVariable Long id,
        @Valid @RequestBody OpBillPaymentRequest request
    ) {
        return service.collectPayment(id, request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('BILLING_CANCEL')")
    public OpBillResponse cancel(@PathVariable Long id) {
        return service.cancelBill(id);
    }
}
