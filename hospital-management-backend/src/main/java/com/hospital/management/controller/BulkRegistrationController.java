package com.hospital.management.controller;

import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.dto.BulkPoolSummaryResponse;
import com.hospital.management.service.BulkRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bulk-patients")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkRegistrationController {
    private final BulkRegistrationService service;

    public BulkRegistrationController(BulkRegistrationService service) {
        this.service = service;
    }

    @GetMapping("/pool")
    public BulkPoolSummaryResponse getPoolSummary() {
        return service.getPoolSummary();
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public BulkGenerationResponse generate(@Valid @RequestBody BulkGenerationRequest request) {
        return service.generateBulkPatients(request);
    }
}
