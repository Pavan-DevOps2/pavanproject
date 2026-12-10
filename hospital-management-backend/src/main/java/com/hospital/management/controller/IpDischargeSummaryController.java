package com.hospital.management.controller;

import com.hospital.management.dto.IpDischargeSummaryRequest;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpDischargeWorklistPageResponse;
import com.hospital.management.service.IpDischargeSummaryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/ip/discharge-summary")
public class IpDischargeSummaryController {

    private final IpDischargeSummaryService service;

    public IpDischargeSummaryController(IpDischargeSummaryService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'DOCTOR_WORKBENCH', 'NURSING_VIEW', 'NURSING_CARE')")
    public List<IpDischargeSummaryResponse> search(
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return service.search(query, status);
    }

    @GetMapping("/worklist")
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'DOCTOR_WORKBENCH', 'NURSING_VIEW', 'NURSING_CARE')")
    public IpDischargeWorklistPageResponse searchWorklist(
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "ADMITTED") String admissionStatus,
        @RequestParam(defaultValue = "ALL") String summaryStatus,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.searchWorklist(query, admissionStatus, summaryStatus, fromDate, toDate, page, size);
    }

    @GetMapping("/{ipid}")
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'DOCTOR_WORKBENCH', 'NURSING_VIEW', 'NURSING_CARE')")
    public IpDischargeSummaryResponse getByIpid(@PathVariable String ipid) {
        return service.getByIpid(ipid);
    }

    @GetMapping("/{ipid}/auto-draft")
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'DOCTOR_WORKBENCH')")
    public java.util.Map<String, String> getAutoDraft(@PathVariable String ipid) {
        return service.buildAutoDraft(ipid);
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'DOCTOR_WORKBENCH')")
    public IpDischargeSummaryResponse saveDraft(@Valid @RequestBody IpDischargeSummaryRequest request) {
        return service.saveDraft(request);
    }

    @PostMapping("/{ipid}/finalize")
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'DOCTOR_WORKBENCH')")
    public IpDischargeSummaryResponse finalizeSummary(
        @PathVariable String ipid,
        @RequestParam(defaultValue = "false") boolean dischargeNow,
        @RequestParam(defaultValue = "CLEANING") String bedNextStatus
    ) {
        return service.finalizeSummary(ipid, dischargeNow, bedNextStatus);
    }
}
