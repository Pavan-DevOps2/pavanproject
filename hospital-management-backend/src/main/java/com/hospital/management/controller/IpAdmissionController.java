package com.hospital.management.controller;

import com.hospital.management.dto.BedStatusResponse;
import com.hospital.management.dto.IpAdmissionRequest;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpReportResponse;
import com.hospital.management.dto.IpTransferRequest;
import com.hospital.management.dto.IpTransferResponse;
import com.hospital.management.dto.OpLookupResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.IpAdmissionService;
import com.hospital.management.service.IpReportService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ip")
public class IpAdmissionController {
    private final IpAdmissionService ipService;
    private final IpReportService ipReportService;

    public IpAdmissionController(IpAdmissionService ipService, IpReportService ipReportService) {
        this.ipService = ipService;
        this.ipReportService = ipReportService;
    }

    @GetMapping("/lookup-op")
    @PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'BILLING_IP', 'BILLING_REPORTS', 'LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS')")
    public List<OpLookupResponse> lookupOp(@RequestParam(defaultValue = "") String query) {
        return ipService.lookupOp(query);
    }

    @PostMapping("/admissions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('IP_ADMIT')")
    public IpAdmissionResponse admit(@Valid @RequestBody IpAdmissionRequest request) {
        return ipService.admit(request);
    }

    @GetMapping("/admissions")
    @PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'IP_DISCHARGE_SUMMARY', 'IP_ROUNDS', 'IP_DIET_SERVICES', 'NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS', 'BILLING_IP', 'BILLING_REPORTS', 'LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS', 'BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public List<IpAdmissionResponse> searchAdmissions(
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return ipService.searchAdmissions(query, status);
    }

    @GetMapping("/admissions/{ipid}")
    @PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'IP_DISCHARGE_SUMMARY', 'IP_ROUNDS', 'IP_DIET_SERVICES', 'NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS', 'BILLING_IP', 'BILLING_REPORTS', 'LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS', 'BB_VIEW', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public IpAdmissionResponse getByIpid(@PathVariable String ipid) {
        return ipService.getByIpid(ipid);
    }

    @PostMapping("/admissions/{ipid}/cancel")
    @PreAuthorize("hasAuthority('IP_ADMIT')")
    public IpAdmissionResponse cancelAdmission(@PathVariable String ipid) {
        return ipService.cancelAdmission(ipid);
    }

    @PostMapping("/admissions/{ipid}/discharge")
    @PreAuthorize("hasAuthority('IP_ADMIT')")
    public IpAdmissionResponse discharge(
        @PathVariable String ipid,
        @RequestParam(defaultValue = "false") boolean toBeAvailable,
        @RequestParam(required = false) String nextBedStatus
    ) {
        if (nextBedStatus != null && !nextBedStatus.isBlank()) {
            return ipService.discharge(ipid, nextBedStatus);
        }
        return ipService.discharge(ipid, toBeAvailable);
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('IP_ADMIT')")
    public IpTransferResponse transfer(@Valid @RequestBody IpTransferRequest request) {
        return ipService.transfer(request);
    }

    @GetMapping("/transfers")
    @PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'BILLING_IP', 'BILLING_REPORTS', 'LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS')")
    public List<IpTransferResponse> transfers(@RequestParam(defaultValue = "") String ipid) {
        return ipService.getTransfers(ipid);
    }

    @GetMapping("/beds")
    @PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'IP_DISCHARGE_SUMMARY', 'IP_ROUNDS', 'IP_DIET_SERVICES', 'NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS', 'BILLING_IP', 'BILLING_REPORTS', 'LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS', 'BULK_OPERATIONS')")
    public BedStatusResponse bedStatus(
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String bedType
    ) {
        return ipService.getBedStatus(wardName, status, bedType);
    }

    @PatchMapping("/beds/{bedId}/status")
    @PreAuthorize("hasAuthority('IP_ADMIT')")
    public BedStatusResponse.BedItem updateBedStatus(
        @PathVariable Long bedId,
        @RequestBody Map<String, String> body
    ) {
        return ipService.updateBedStatus(bedId, body.get("status"));
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('IP_REPORTS')")
    public IpReportResponse reports(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "DEPT_WISE") String classification,
        @RequestParam(defaultValue = "BOTH") String viewMode,
        @RequestParam(defaultValue = "ALL") String source,
        @RequestParam(required = false) List<String> departments,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String admissionType,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String address
    ) {
        return ipReportService.generateReport(
            fromDate, toDate, classification, viewMode, SecurityUtils.resolveReportSource(source), departments,
            specialization, doctor, wardName, status, admissionType, feeType, address
        );
    }
}
