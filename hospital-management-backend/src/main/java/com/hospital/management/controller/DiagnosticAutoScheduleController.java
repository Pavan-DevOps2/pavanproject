package com.hospital.management.controller;

import com.hospital.management.dto.DiagnosticAutoDtos.*;
import com.hospital.management.service.DiagnosticAutoSchedulerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/diagnostic-auto-schedules")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class DiagnosticAutoScheduleController {

    private final DiagnosticAutoSchedulerService service;

    public DiagnosticAutoScheduleController(DiagnosticAutoSchedulerService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiagnosticAutoScheduleResponse> list(
        @RequestParam(required = false) String diagnosticType,
        @RequestParam(required = false) String encounterType
    ) {
        return service.listSchedules(diagnosticType, encounterType);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiagnosticAutoScheduleResponse create(@Valid @RequestBody DiagnosticAutoScheduleRequest request) {
        return service.createSchedule(request);
    }

    @PutMapping("/{id}")
    public DiagnosticAutoScheduleResponse update(@PathVariable Long id, @Valid @RequestBody DiagnosticAutoScheduleRequest request) {
        return service.updateSchedule(id, request);
    }

    @PatchMapping("/{id}/toggle")
    public DiagnosticAutoScheduleResponse toggle(@PathVariable Long id) {
        return service.toggleSchedule(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteSchedule(id);
    }

    @PostMapping("/{id}/run-now")
    public DiagnosticAutoRunLogResponse runNow(@PathVariable Long id) {
        return service.runScheduleNow(id);
    }

    @GetMapping("/{id}/progress")
    public ScheduleProgressResponse progress(@PathVariable Long id) {
        return service.getTodayProgress(id);
    }

    @GetMapping("/logs")
    public List<DiagnosticAutoRunLogResponse> logs(
        @RequestParam(required = false) Long scheduleId,
        @RequestParam(defaultValue = "25") int limit
    ) {
        return service.listLogs(scheduleId, limit);
    }
}
