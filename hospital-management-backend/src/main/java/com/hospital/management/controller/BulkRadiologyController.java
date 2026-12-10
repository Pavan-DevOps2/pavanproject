package com.hospital.management.controller;

import com.hospital.management.dto.BulkRadiologyDtos.*;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.service.BulkRadiologyService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/bulk-radiology")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkRadiologyController {

    private final BulkRadiologyService service;

    public BulkRadiologyController(BulkRadiologyService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public SummaryResponse summary(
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
    public GenerateResponse generate(@Valid @RequestBody GenerateRequest request) {
        return service.generate(request);
    }

    @GetMapping("/recent")
    public LabPageResponse<RadiologyDtos.OrderResponse> recent(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.getRecentBulkOrders(encounterType, search, page, size);
    }
}
