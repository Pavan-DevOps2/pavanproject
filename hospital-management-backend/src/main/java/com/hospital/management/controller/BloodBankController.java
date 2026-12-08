package com.hospital.management.controller;

import com.hospital.management.dto.BloodBankDtos.*;
import com.hospital.management.service.BloodBankService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/blood-bank")
public class BloodBankController {

    private final BloodBankService service;

    public BloodBankController(BloodBankService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_LAB_COMPONENT', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_REPORTS')")
    public DashboardResponse dashboard() {
        return service.getDashboard();
    }

    // ---- Donors ----

    @GetMapping("/donors")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_REPORTS')")
    public List<DonorResponse> listDonors(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) String bloodGroup,
        @RequestParam(defaultValue = "ALL") String deferralStatus
    ) {
        return service.listDonors(query, bloodGroup, deferralStatus);
    }

    @PostMapping("/donors")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_DONOR_COLLECTION')")
    public DonorResponse registerDonor(@Valid @RequestBody DonorRequest request) {
        return service.registerDonor(request);
    }

    @PutMapping("/donors/{id}")
    @PreAuthorize("hasAuthority('BB_DONOR_COLLECTION')")
    public DonorResponse updateDonor(@PathVariable Long id, @Valid @RequestBody DonorRequest request) {
        return service.updateDonor(id, request);
    }

    // ---- Collections ----

    @GetMapping("/collections")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_LAB_COMPONENT', 'BB_REPORTS')")
    public List<CollectionResponse> listCollections(
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "ALL") String labStatus
    ) {
        return service.listCollections(query, labStatus);
    }

    @PostMapping("/collections")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_DONOR_COLLECTION')")
    public CollectionResponse recordCollection(@Valid @RequestBody CollectionRequest request) {
        return service.recordCollection(request);
    }

    // ---- Lab Screening ----

    @GetMapping("/lab-tests")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_LAB_COMPONENT', 'BB_REPORTS')")
    public List<LabScreeningResponse> listLabTests(@RequestParam(defaultValue = "ALL") String status) {
        return service.listLabScreenings(status);
    }

    @PostMapping("/lab-tests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_LAB_COMPONENT')")
    public LabScreeningResponse recordLabTest(@Valid @RequestBody LabScreeningRequest request) {
        return service.recordLabScreening(request);
    }

    // ---- Components & Inventory ----

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_LAB_COMPONENT', 'BB_CROSSMATCH_ISSUE', 'BB_REPORTS')")
    public List<ComponentUnitResponse> listInventory(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) String bloodGroup,
        @RequestParam(defaultValue = "ALL") String componentType,
        @RequestParam(defaultValue = "ALL") String stockStatus
    ) {
        return service.listInventory(query, bloodGroup, componentType, stockStatus);
    }

    @PostMapping("/components")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_LAB_COMPONENT')")
    public ComponentUnitResponse prepareComponent(@Valid @RequestBody ComponentPrepRequest request) {
        return service.prepareComponent(request);
    }

    @PatchMapping("/inventory/{id}/status")
    @PreAuthorize("hasAnyAuthority('BB_LAB_COMPONENT', 'BB_DONOR_COLLECTION')")
    public ComponentUnitResponse updateUnitStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return service.updateUnitStatus(id, body.get("status"), body.get("discardReason"));
    }

    // ---- Requests & Sample Acceptance ----

    @GetMapping("/requests")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_REPORTS', 'NURSING_VIEW', 'NURSING_CARE')")
    public List<BloodRequestResponse> listRequests(
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return service.listRequests(query, status);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'NURSING_CARE')")
    public BloodRequestResponse createRequest(@Valid @RequestBody BloodRequestCreate request) {
        return service.createBloodRequest(request);
    }

    @PostMapping("/requests/{id}/sample-decision")
    @PreAuthorize("hasAuthority('BB_CROSSMATCH_ISSUE')")
    public BloodRequestResponse sampleDecision(
        @PathVariable Long id,
        @Valid @RequestBody SampleDecisionRequest request
    ) {
        return service.recordSampleDecision(id, request);
    }

    // ---- Crossmatch ----

    @GetMapping("/crossmatches")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_REPORTS')")
    public List<CrossmatchResponse> listCrossmatches(
        @RequestParam(required = false) Long requestId,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return service.listCrossmatches(requestId, status);
    }

    @PostMapping("/crossmatches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_CROSSMATCH_ISSUE')")
    public CrossmatchResponse performCrossmatch(@Valid @RequestBody CrossmatchCreateRequest request) {
        return service.performCrossmatch(request);
    }

    // ---- Blood Issue ----

    @GetMapping("/issues")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_REPORTS', 'NURSING_VIEW', 'NURSING_CARE')")
    public List<BloodIssueResponse> listIssues(
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return service.listIssues(query, status);
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BB_CROSSMATCH_ISSUE')")
    public BloodIssueResponse issueUnit(@Valid @RequestBody BloodIssueCreateRequest request) {
        return service.issueBloodUnit(request);
    }

    // ---- Transfusion Monitoring ----

    @GetMapping("/transfusions")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_TRANSFUSION_NURSE', 'BB_CROSSMATCH_ISSUE', 'BB_REPORTS', 'NURSING_VIEW', 'NURSING_CARE')")
    public List<TransfusionMonitorResponse> listTransfusions(@RequestParam(required = false) String query) {
        return service.listTransfusions(query);
    }

    @PostMapping("/transfusions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('BB_TRANSFUSION_NURSE', 'BB_CROSSMATCH_ISSUE', 'NURSING_CARE')")
    public TransfusionMonitorResponse recordTransfusion(@Valid @RequestBody TransfusionMonitorRequest request) {
        return service.recordTransfusion(request);
    }

    // ---- Blood Returns ----

    @GetMapping("/returns")
    @PreAuthorize("hasAnyAuthority('BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_REPORTS')")
    public List<BloodReturnResponse> listReturns(@RequestParam(required = false) String query) {
        return service.listReturns(query);
    }

    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public BloodReturnResponse recordReturn(@Valid @RequestBody BloodReturnRequest request) {
        return service.recordBloodReturn(request);
    }
}
