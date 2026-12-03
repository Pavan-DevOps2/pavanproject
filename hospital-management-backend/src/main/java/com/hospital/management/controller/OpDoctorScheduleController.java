package com.hospital.management.controller;

import com.hospital.management.dto.OpDoctorScheduleRequest;
import com.hospital.management.dto.OpDoctorScheduleResponse;
import com.hospital.management.service.OpDoctorScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/op/departments/schedules")
public class OpDoctorScheduleController {

    private final OpDoctorScheduleService service;

    public OpDoctorScheduleController(OpDoctorScheduleService service) {
        this.service = service;
    }

    @GetMapping
    public List<OpDoctorScheduleResponse> list(
        @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String dayOfWeek,
        @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        return service.list(departmentId, specialization, dayOfWeek, includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public List<OpDoctorScheduleResponse> create(@Valid @RequestBody OpDoctorScheduleRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public OpDoctorScheduleResponse update(
        @PathVariable Long id,
        @Valid @RequestBody OpDoctorScheduleRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public OpDoctorScheduleResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
