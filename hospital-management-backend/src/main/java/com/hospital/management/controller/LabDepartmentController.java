package com.hospital.management.controller;

import com.hospital.management.dto.LabDepartmentRequest;
import com.hospital.management.dto.LabDepartmentResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.service.LabDepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/departments")
@CrossOrigin(origins = "http://localhost:5173")
public class LabDepartmentController {
    private final LabDepartmentService service;

    public LabDepartmentController(LabDepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public LabPageResponse<LabDepartmentResponse> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.list(search, active, page, size);
    }

    @GetMapping("/{id}")
    public LabDepartmentResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabDepartmentResponse create(@Valid @RequestBody LabDepartmentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabDepartmentResponse update(
        @PathVariable Long id,
        @Valid @RequestBody LabDepartmentRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabDepartmentResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
