package com.hospital.management.controller;

import com.hospital.management.dto.IpAdvanceRequest;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpFinalizeBillRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.service.IpBillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/billing/ip")
@CrossOrigin(origins = "http://localhost:5173")
public class IpBillingController {
    private final IpBillingService service;

    public IpBillingController(IpBillingService service) {
        this.service = service;
    }

    @GetMapping("/admissions/{admissionId}/ledger")
    public IpBillingLedgerResponse getLedger(@PathVariable Long admissionId) {
        return service.getLedger(admissionId);
    }

    @GetMapping("/ledger")
    public IpBillingLedgerResponse getLedgerByIpid(@RequestParam String ipid) {
        return service.getLedgerByIpid(ipid);
    }

    @PostMapping("/charges")
    @ResponseStatus(HttpStatus.CREATED)
    public IpBillingLedgerResponse postCharge(@Valid @RequestBody IpChargeRequest request) {
        return service.postCharge(request);
    }

    @PostMapping("/admissions/{admissionId}/bed-rent")
    public IpBillingLedgerResponse postBedRent(@PathVariable Long admissionId) {
        return service.postDailyBedRent(admissionId);
    }

    @PostMapping("/charges/{chargeId}/cancel")
    public IpBillingLedgerResponse cancelCharge(@PathVariable Long chargeId) {
        return service.cancelCharge(chargeId);
    }

    @PostMapping("/advances")
    @ResponseStatus(HttpStatus.CREATED)
    public IpBillingLedgerResponse recordAdvance(@Valid @RequestBody IpAdvanceRequest request) {
        return service.recordAdvance(request);
    }

    @PostMapping("/finalize")
    public IpBillingLedgerResponse finalizeBill(@Valid @RequestBody IpFinalizeBillRequest request) {
        return service.finalizeBill(request);
    }

    @GetMapping("/final-bills")
    public LabPageResponse<IpBillingLedgerResponse.IpFinalBillDto> listFinalBills(
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listFinalBills(search, page, size);
    }
}
