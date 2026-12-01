package com.hospital.management.controller;

import com.hospital.management.dto.BedRequest;
import com.hospital.management.dto.DepartmentRequest;
import com.hospital.management.dto.IpManagementOverviewResponse;
import com.hospital.management.dto.WardRequest;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.WardBed;
import com.hospital.management.service.IpManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ip/management")
@CrossOrigin(origins = "http://localhost:5173")
public class IpManagementController {
    private final IpManagementService managementService;

    public IpManagementController(IpManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping
    public IpManagementOverviewResponse getOverview() {
        return managementService.getOverview();
    }

    @GetMapping("/departments")
    public List<IpDepartment> listDepartments() {
        return managementService.listDepartments();
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public IpDepartment createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return managementService.createDepartment(request);
    }

    @GetMapping("/wards")
    public List<IpWard> listWards() {
        return managementService.listWards();
    }

    @PostMapping("/wards")
    @ResponseStatus(HttpStatus.CREATED)
    public IpWard createWard(@Valid @RequestBody WardRequest request) {
        return managementService.createWard(request);
    }

    @PostMapping("/beds")
    @ResponseStatus(HttpStatus.CREATED)
    public WardBed createBed(@Valid @RequestBody BedRequest request) {
        return managementService.createBed(request);
    }

    @DeleteMapping("/wards/{wardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWard(@PathVariable Long wardId) {
        managementService.deleteWard(wardId);
    }

    @DeleteMapping("/beds/{bedId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBed(@PathVariable Long bedId) {
        managementService.deleteBed(bedId);
    }
}
