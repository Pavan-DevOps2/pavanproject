package com.hospital.management.controller;

import com.hospital.management.dto.LabParameterReorderRequest;
import com.hospital.management.dto.LabReferenceRangeRequest;
import com.hospital.management.dto.LabReferenceRangeResponse;
import com.hospital.management.dto.LabTestParameterRequest;
import com.hospital.management.dto.LabTestParameterResponse;
import com.hospital.management.service.LabParameterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lab")
@CrossOrigin(origins = "http://localhost:5173")
public class LabParameterController {
    private final LabParameterService service;

    public LabParameterController(LabParameterService service) {
        this.service = service;
    }

    @GetMapping("/tests/{id}/parameters")
    public List<LabTestParameterResponse> listByTest(
        @PathVariable Long id,
        @RequestParam(defaultValue = "true") boolean includeInactive
    ) {
        return service.listByTest(id, includeInactive);
    }

    @PostMapping("/tests/{id}/parameters")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestParameterResponse create(
        @PathVariable Long id,
        @Valid @RequestBody LabTestParameterRequest request
    ) {
        return service.create(id, request);
    }

    @PutMapping("/parameters/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestParameterResponse update(
        @PathVariable Long id,
        @Valid @RequestBody LabTestParameterRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/parameters/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestParameterResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @PutMapping("/tests/{id}/parameters/reorder")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public List<LabTestParameterResponse> reorder(
        @PathVariable Long id,
        @Valid @RequestBody LabParameterReorderRequest request
    ) {
        return service.reorder(id, request);
    }

    @GetMapping("/parameters/{id}/ranges")
    public List<LabReferenceRangeResponse> listRanges(
        @PathVariable Long id,
        @RequestParam(defaultValue = "true") boolean includeInactive
    ) {
        return service.listRanges(id, includeInactive);
    }

    @PostMapping("/parameters/{id}/ranges")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReferenceRangeResponse createRange(
        @PathVariable Long id,
        @Valid @RequestBody LabReferenceRangeRequest request
    ) {
        return service.createRange(id, request);
    }

    @PutMapping("/ranges/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReferenceRangeResponse updateRange(
        @PathVariable Long id,
        @Valid @RequestBody LabReferenceRangeRequest request
    ) {
        return service.updateRange(id, request);
    }

    @PatchMapping("/ranges/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReferenceRangeResponse toggleRangeStatus(@PathVariable Long id) {
        return service.toggleRangeStatus(id);
    }

    @DeleteMapping("/ranges/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public void deleteRange(@PathVariable Long id) {
        service.deleteRange(id);
    }
}
