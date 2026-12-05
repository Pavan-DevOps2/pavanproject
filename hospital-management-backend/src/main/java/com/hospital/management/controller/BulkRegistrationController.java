package com.hospital.management.controller;

import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.dto.BulkPoolSummaryResponse;
import com.hospital.management.service.BulkRegistrationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/bulk-patients")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkRegistrationController {
    private final BulkRegistrationService service;

    public BulkRegistrationController(BulkRegistrationService service) {
        this.service = service;
    }

    @GetMapping("/pool")
    public BulkPoolSummaryResponse getPoolSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return service.getPoolSummary(date);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public BulkGenerationResponse generate(@Valid @RequestBody BulkGenerationRequest request) {
        return service.generateBulkPatients(request);
    }
}
