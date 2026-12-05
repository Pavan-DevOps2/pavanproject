package com.hospital.management.controller;

import com.hospital.management.dto.IpBillingReportResponse;
import com.hospital.management.dto.OpBillingReportResponse;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.BillingReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports/billing")
@PreAuthorize("hasAuthority('BILLING_REPORTS')")
public class BillingReportController {
    private final BillingReportService service;

    public BillingReportController(BillingReportService service) {
        this.service = service;
    }

    @GetMapping("/op")
    public OpBillingReportResponse getOpBillingReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String paymentMode,
        @RequestParam(required = false) String serviceCategory,
        @RequestParam(required = false) String labDepartment,
        @RequestParam(required = false) Long serviceId,
        @RequestParam(required = false) Long labTestId,
        @RequestParam(required = false) String investigation,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String patientType,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String caseType,
        @RequestParam(required = false) String gender,
        @RequestParam(required = false) String dataSource,
        @RequestParam(required = false) String address,
        @RequestParam(required = false) Boolean onlyLab,
        @RequestParam(required = false) Boolean dueOnly,
        @RequestParam(defaultValue = "category") String groupBy
    ) {
        return service.getOpBillingReport(
            fromDate, toDate, search, status, paymentMode, serviceCategory, labDepartment,
            serviceId, labTestId, investigation, specialization, doctor, patientType,
            unitName, feeType, caseType, gender, SecurityUtils.resolveReportSource(dataSource),
            address, onlyLab, dueOnly, groupBy
        );
    }

    @GetMapping("/ip")
    public IpBillingReportResponse getIpBillingReport(
        @RequestParam(defaultValue = "CHARGES") String reportType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String subDepartment,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String wardName,
        @RequestParam(required = false) String bedType,
        @RequestParam(required = false) String admissionStatus,
        @RequestParam(required = false) String admissionType,
        @RequestParam(required = false) String patientType,
        @RequestParam(required = false) String unitName,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) String gender,
        @RequestParam(required = false) String dataSource,
        @RequestParam(required = false) String serviceCategory,
        @RequestParam(required = false) String labDepartment,
        @RequestParam(required = false) Long serviceId,
        @RequestParam(required = false) Long labTestId,
        @RequestParam(required = false) String investigation,
        @RequestParam(required = false) String sourceType,
        @RequestParam(required = false) String chargeState,
        @RequestParam(required = false) String paymentMode,
        @RequestParam(required = false) String entryType,
        @RequestParam(required = false) String finalBillStatus,
        @RequestParam(required = false) Boolean onlyLab,
        @RequestParam(required = false) Boolean dueOnly,
        @RequestParam(required = false) String address,
        @RequestParam(defaultValue = "category") String groupBy
    ) {
        return service.getIpBillingReport(
            reportType, fromDate, toDate, search, specialization, subDepartment, doctor,
            wardName, bedType, admissionStatus, admissionType, patientType, unitName, feeType,
            gender, SecurityUtils.resolveReportSource(dataSource), serviceCategory, labDepartment,
            serviceId, labTestId, investigation, sourceType, chargeState, paymentMode, entryType,
            finalBillStatus, onlyLab, dueOnly, address, groupBy
        );
    }
}
