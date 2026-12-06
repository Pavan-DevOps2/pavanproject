package com.hospital.management.controller;

import com.hospital.management.dto.LabOperationReportResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.LabReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports/lab")
@PreAuthorize("hasAuthority('LAB_REPORTS')")
public class LabReportController {
    private final LabReportService service;

    public LabReportController(LabReportService service) {
        this.service = service;
    }

    @GetMapping
    public LabOperationReportResponse getLabReport(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(defaultValue = "ALL") String dataSource,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String labDepartment,
        @RequestParam(required = false) Long testId,
        @RequestParam(required = false) String investigation,
        @RequestParam(required = false) String sampleType,
        @RequestParam(required = false) String testType,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String billingStatus,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String bedType,
        @RequestParam(required = false) String admissionStatus,
        @RequestParam(required = false) String patientType,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String address,
        @RequestParam(defaultValue = "labDepartment") String groupBy
    ) {
        return service.getLabReport(
            encounterType, SecurityUtils.resolveReportSource(dataSource), fromDate, toDate, search,
            labDepartment, testId, investigation, sampleType, testType, status, billingStatus,
            priority, specialization, doctor, wardName, bedType, admissionStatus, patientType,
            unitName, feeType, address, groupBy
        );
    }
}
