package com.hospital.management.controller;

import com.hospital.management.dto.LabDashboardResponse;
import com.hospital.management.service.LabDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/lab/dashboard")
@PreAuthorize("hasAnyAuthority('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS')")
public class LabDashboardController {

    private final LabDashboardService dashboardService;

    public LabDashboardController(LabDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public LabDashboardResponse getDashboard(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String encounterType,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String sampleType
    ) {
        return dashboardService.getDashboard(fromDate, toDate, encounterType, department, sampleType);
    }
}
