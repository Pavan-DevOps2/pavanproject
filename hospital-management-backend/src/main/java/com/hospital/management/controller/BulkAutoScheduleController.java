package com.hospital.management.controller;

import com.hospital.management.dto.BulkAutoDtos.*;
import com.hospital.management.service.BulkAutoSchedulerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bulk-patients/auto-schedules")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class BulkAutoScheduleController {

    private final BulkAutoSchedulerService service;

    public BulkAutoScheduleController(BulkAutoSchedulerService service) {
        this.service = service;
    }

    @GetMapping
    public List<ScheduleResponse> list() {
        return service.listSchedules();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse create(@Valid @RequestBody ScheduleRequest request) {
        return service.createSchedule(request);
    }

    @PutMapping("/{id}")
    public ScheduleResponse update(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        return service.updateSchedule(id, request);
    }

    @PatchMapping("/{id}/toggle")
    public ScheduleResponse toggle(@PathVariable Long id) {
        return service.toggleSchedule(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteSchedule(id);
    }

    @GetMapping("/{id}/progress")
    public ScheduleProgressResponse progress(@PathVariable Long id) {
        return service.getTodayProgress(id);
    }

    @PostMapping("/{id}/run-now")
    public RunLogResponse runNow(@PathVariable Long id) {
        return service.runScheduleNow(id);
    }

    @GetMapping("/logs")
    public List<RunLogResponse> logs(
        @RequestParam(required = false) Long scheduleId,
        @RequestParam(defaultValue = "25") int limit
    ) {
        return service.listLogs(scheduleId, limit);
    }
}
