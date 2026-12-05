package com.hospital.management.controller;

import com.hospital.management.dto.RegistrationReportResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAuthority('OP_REPORTS')")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/registrations")
    public RegistrationReportResponse getRegistrationReport(
        @RequestParam(defaultValue = "ALL") String type,
        @RequestParam(defaultValue = "ALL") String source,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String patientType,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String caseType,
        @RequestParam(required = false) String address,
        @RequestParam(defaultValue = "specialization") String groupBy
    ) {
        return reportService.getRegistrationReport(
            type, SecurityUtils.resolveReportSource(source), fromDate, toDate, specialization, doctor, patientType, unitName, feeType, caseType, address, groupBy
        );
    }
}
