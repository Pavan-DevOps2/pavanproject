package com.hospital.management.controller;

import com.hospital.management.dto.IpAutoDtos.*;
import com.hospital.management.service.IpAutoSchedulerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ip/auto-schedules")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class IpAutoScheduleController {

    private final IpAutoSchedulerService service;

    public IpAutoScheduleController(IpAutoSchedulerService service) {
        this.service = service;
    }

    @GetMapping
    public List<IpAutoScheduleResponse> list() {
        return service.listSchedules();
    }

    @GetMapping("/occupancy-summary")
    public IpOccupancySummaryResponse occupancySummary() {
        return service.getOccupancySummary();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IpAutoScheduleResponse create(@Valid @RequestBody IpAutoScheduleRequest request) {
        return service.createSchedule(request);
    }

    @PutMapping("/{id}")
    public IpAutoScheduleResponse update(@PathVariable Long id, @Valid @RequestBody IpAutoScheduleRequest request) {
        return service.updateSchedule(id, request);
    }

    @PatchMapping("/{id}/toggle")
    public IpAutoScheduleResponse toggle(@PathVariable Long id) {
        return service.toggleSchedule(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteSchedule(id);
    }

    @PostMapping("/{id}/run-now")
    public IpAutoRunLogResponse runNow(@PathVariable Long id) {
        return service.runScheduleNow(id);
    }

    @GetMapping("/logs")
    public List<IpAutoRunLogResponse> logs(
        @RequestParam(required = false) Long scheduleId,
        @RequestParam(defaultValue = "25") int limit
    ) {
        return service.listLogs(scheduleId, limit);
    }
}
