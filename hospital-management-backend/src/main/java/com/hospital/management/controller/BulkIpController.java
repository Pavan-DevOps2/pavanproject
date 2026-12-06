package com.hospital.management.controller;

import com.hospital.management.dto.BulkIpGenerationRequest;
import com.hospital.management.dto.BulkIpGenerationResponse;
import com.hospital.management.dto.BulkIpSummaryResponse;
import com.hospital.management.service.BulkIpAdmissionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ip/bulk-admissions")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkIpController {
    private final BulkIpAdmissionService service;

    public BulkIpController(BulkIpAdmissionService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public BulkIpSummaryResponse getSummary(
        @RequestParam(defaultValue = "true") boolean todayOnly,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return service.getSummary(todayOnly, date);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public BulkIpGenerationResponse generate(
        @Valid @RequestBody BulkIpGenerationRequest request,
        @RequestParam(defaultValue = "true") boolean todayOnly
    ) {
        return service.generate(request, todayOnly);
    }
}
