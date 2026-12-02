package com.hospital.management.controller;

import com.hospital.management.dto.BulkInvestigationGenerateRequest;
import com.hospital.management.dto.BulkInvestigationGenerateResponse;
import com.hospital.management.dto.BulkInvestigationSummaryResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.service.BulkInvestigationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/bulk-investigations")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkInvestigationController {
    private final BulkInvestigationService service;

    public BulkInvestigationController(BulkInvestigationService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public BulkInvestigationSummaryResponse summary(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(defaultValue = "ALL") String source,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String search
    ) {
        return service.getSummary(encounterType, source, fromDate, toDate, specialization, search);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public BulkInvestigationGenerateResponse generate(@Valid @RequestBody BulkInvestigationGenerateRequest request) {
        return service.generate(request);
    }

    @GetMapping("/recent")
    public LabPageResponse<LabOrderResponse> recent(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.getRecentBulkOrders(encounterType, search, page, size);
    }
}
