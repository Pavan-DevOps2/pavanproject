package com.hospital.management.controller;

import com.hospital.management.dto.OpDepartmentRequest;
import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.service.OpDepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/op/departments")
@CrossOrigin(origins = "http://localhost:5173")
public class OpDepartmentController {
    private final OpDepartmentService service;

    public OpDepartmentController(OpDepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<OpDepartmentResponse> list(
        @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        return service.list(includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public OpDepartmentResponse create(@Valid @RequestBody OpDepartmentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public OpDepartmentResponse update(
        @PathVariable Long id,
        @Valid @RequestBody OpDepartmentRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public OpDepartmentResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }
}
