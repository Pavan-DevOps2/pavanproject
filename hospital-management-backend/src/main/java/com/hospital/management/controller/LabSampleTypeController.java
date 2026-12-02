package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabSampleTypeRequest;
import com.hospital.management.dto.LabSampleTypeResponse;
import com.hospital.management.service.LabSampleTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/sample-types")
@CrossOrigin(origins = "http://localhost:5173")
public class LabSampleTypeController {
    private final LabSampleTypeService service;

    public LabSampleTypeController(LabSampleTypeService service) {
        this.service = service;
    }

    @GetMapping
    public LabPageResponse<LabSampleTypeResponse> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.list(search, active, page, size);
    }

    @GetMapping("/{id}")
    public LabSampleTypeResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabSampleTypeResponse create(@Valid @RequestBody LabSampleTypeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabSampleTypeResponse update(
        @PathVariable Long id,
        @Valid @RequestBody LabSampleTypeRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabSampleTypeResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
