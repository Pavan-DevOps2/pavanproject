package com.hospital.management.controller;

import com.hospital.management.dto.BedStatusResponse;
import com.hospital.management.dto.IpAdmissionRequest;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpReportResponse;
import com.hospital.management.dto.IpTransferRequest;
import com.hospital.management.dto.IpTransferResponse;
import com.hospital.management.dto.OpLookupResponse;
import com.hospital.management.service.IpAdmissionService;
import com.hospital.management.service.IpReportService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ip")
@CrossOrigin(origins = "http://localhost:5173")
public class IpAdmissionController {
    private final IpAdmissionService ipService;
    private final IpReportService ipReportService;

    public IpAdmissionController(IpAdmissionService ipService, IpReportService ipReportService) {
        this.ipService = ipService;
        this.ipReportService = ipReportService;
    }

    @GetMapping("/lookup-op")
    public List<OpLookupResponse> lookupOp(@RequestParam(defaultValue = "") String query) {
        return ipService.lookupOp(query);
    }

    @PostMapping("/admissions")
    @ResponseStatus(HttpStatus.CREATED)
    public IpAdmissionResponse admit(@Valid @RequestBody IpAdmissionRequest request) {
        return ipService.admit(request);
    }

    @GetMapping("/admissions")
    public List<IpAdmissionResponse> searchAdmissions(
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return ipService.searchAdmissions(query, status);
    }

    @GetMapping("/admissions/{ipid}")
    public IpAdmissionResponse getByIpid(@PathVariable String ipid) {
        return ipService.getByIpid(ipid);
    }

    @PostMapping("/admissions/{ipid}/cancel")
    public IpAdmissionResponse cancelAdmission(@PathVariable String ipid) {
        return ipService.cancelAdmission(ipid);
    }

    @PostMapping("/admissions/{ipid}/discharge")
    public IpAdmissionResponse discharge(
        @PathVariable String ipid,
        @RequestParam(defaultValue = "false") boolean toBeAvailable
    ) {
        return ipService.discharge(ipid, toBeAvailable);
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    public IpTransferResponse transfer(@Valid @RequestBody IpTransferRequest request) {
        return ipService.transfer(request);
    }

    @GetMapping("/transfers")
    public List<IpTransferResponse> transfers(@RequestParam(defaultValue = "") String ipid) {
        return ipService.getTransfers(ipid);
    }

    @GetMapping("/beds")
    public BedStatusResponse bedStatus(
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String bedType
    ) {
        return ipService.getBedStatus(wardName, status, bedType);
    }

    @PatchMapping("/beds/{bedId}/status")
    public BedStatusResponse.BedItem updateBedStatus(
        @PathVariable Long bedId,
        @RequestBody Map<String, String> body
    ) {
        return ipService.updateBedStatus(bedId, body.get("status"));
    }

    @GetMapping("/reports")
    public IpReportResponse reports(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "DEPT_WISE") String classification,
        @RequestParam(defaultValue = "DETAIL") String viewMode,
        @RequestParam(required = false) List<String> departments,
        @RequestParam(required = false) String address
    ) {
        return ipReportService.generateReport(fromDate, toDate, classification, viewMode, departments, address);
    }
}
