package com.hospital.management.controller;

import com.hospital.management.dto.IpDashboardResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.IpDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ip/dashboard")
@PreAuthorize("hasAnyAuthority('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS')")
public class IpDashboardController {

    private final IpDashboardService ipDashboardService;

    public IpDashboardController(IpDashboardService ipDashboardService) {
        this.ipDashboardService = ipDashboardService;
    }

    @GetMapping
    public IpDashboardResponse getDashboard(
        @RequestParam(defaultValue = "ALL") String source,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String admissionType,
        @RequestParam(required = false) String feeType
    ) {
        return ipDashboardService.getDashboard(
            SecurityUtils.resolveReportSource(source),
            fromDate,
            toDate,
            specialization,
            doctor,
            unitName,
            wardName,
            status,
            admissionType,
            feeType
        );
    }
}
