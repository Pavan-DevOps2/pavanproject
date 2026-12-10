package com.hospital.management.controller;

import com.hospital.management.dto.OpDashboardResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.OpDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/op/dashboard")
@PreAuthorize("hasAuthority('OP_REPORTS')")
public class OpDashboardController {

    private final OpDashboardService opDashboardService;

    public OpDashboardController(OpDashboardService opDashboardService) {
        this.opDashboardService = opDashboardService;
    }

    @GetMapping
    public OpDashboardResponse getDashboard(
        @RequestParam(defaultValue = "ALL") String type,
        @RequestParam(defaultValue = "ALL") String source,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String patientType,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String caseType
    ) {
        return opDashboardService.getDashboard(
            type,
            SecurityUtils.resolveReportSource(source),
            fromDate,
            toDate,
            specialization,
            doctor,
            patientType,
            unitName,
            feeType,
            caseType
        );
    }
}
