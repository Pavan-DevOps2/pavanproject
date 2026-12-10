package com.hospital.management.controller;

import com.hospital.management.dto.IpAdvanceRequest;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpFinalBillPaymentRequest;
import com.hospital.management.dto.IpFinalizeBillRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.PendingDiagnosticBillingItem;
import com.hospital.management.service.IpBillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/billing/ip")
public class IpBillingController {
    private final IpBillingService service;

    public IpBillingController(IpBillingService service) {
        this.service = service;
    }

    @GetMapping("/admissions/{admissionId}/pending-orders")
    @PreAuthorize("hasAnyAuthority('BILLING_IP', 'BILLING_REPORTS')")
    public List<PendingDiagnosticBillingItem> getPendingDoctorOrders(@PathVariable Long admissionId) {
        return service.getPendingDoctorOrders(admissionId);
    }

    @GetMapping("/admissions/{admissionId}/ledger")
    @PreAuthorize("hasAnyAuthority('BILLING_IP', 'BILLING_REPORTS')")
    public IpBillingLedgerResponse getLedger(@PathVariable Long admissionId) {
        return service.getLedger(admissionId);
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAnyAuthority('BILLING_IP', 'BILLING_REPORTS')")
    public IpBillingLedgerResponse getLedgerByIpid(@RequestParam String ipid) {
        return service.getLedgerByIpid(ipid);
    }

    @PostMapping("/charges")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse postCharge(@Valid @RequestBody IpChargeRequest request) {
        return service.postCharge(request);
    }

    @PostMapping("/admissions/{admissionId}/bed-rent")
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse postBedRent(@PathVariable Long admissionId) {
        return service.postDailyBedRent(admissionId);
    }

    @PostMapping("/charges/{chargeId}/cancel")
    @PreAuthorize("hasAuthority('BILLING_CANCEL')")
    public IpBillingLedgerResponse cancelCharge(@PathVariable Long chargeId) {
        return service.cancelCharge(chargeId);
    }

    @PostMapping("/advances")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse recordAdvance(@Valid @RequestBody IpAdvanceRequest request) {
        return service.recordAdvance(request);
    }

    @PostMapping("/advances/{advanceId}/cancel")
    @PreAuthorize("hasAuthority('BILLING_CANCEL')")
    public IpBillingLedgerResponse cancelAdvance(@PathVariable Long advanceId) {
        return service.cancelAdvance(advanceId);
    }

    @PostMapping("/finalize")
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse finalizeBill(@Valid @RequestBody IpFinalizeBillRequest request) {
        return service.finalizeBill(request);
    }

    @PostMapping("/final-bills/{finalBillId}/payments")
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse collectFinalBillPayment(
        @PathVariable Long finalBillId,
        @Valid @RequestBody IpFinalBillPaymentRequest request
    ) {
        return service.collectFinalBillPayment(finalBillId, request);
    }

    @PostMapping("/final-bills/{finalBillId}/cancel")
    @PreAuthorize("hasAuthority('BILLING_CANCEL')")
    public IpBillingLedgerResponse cancelFinalBill(@PathVariable Long finalBillId) {
        return service.cancelFinalBill(finalBillId);
    }

    @PostMapping("/admissions/{admissionId}/discharge-clearance")
    @PreAuthorize("hasAuthority('BILLING_IP')")
    public IpBillingLedgerResponse setDischargeBillingCleared(
        @PathVariable Long admissionId,
        @RequestParam(defaultValue = "true") boolean cleared
    ) {
        return service.setDischargeBillingCleared(admissionId, cleared);
    }

    @GetMapping("/final-bills")
    @PreAuthorize("hasAnyAuthority('BILLING_IP', 'BILLING_REPORTS')")
    public LabPageResponse<IpBillingLedgerResponse.IpFinalBillDto> listFinalBills(
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listFinalBills(search, page, size);
    }
}
