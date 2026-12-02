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
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpDepartment createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return managementService.createDepartment(request);
    }

    @PutMapping("/departments/{departmentId}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpDepartment updateDepartment(
        @PathVariable Long departmentId,
        @Valid @RequestBody DepartmentRequest request
    ) {
        return managementService.updateDepartment(departmentId, request);
    }

    @PatchMapping("/departments/{departmentId}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpDepartment toggleDepartmentStatus(@PathVariable Long departmentId) {
        return managementService.toggleDepartmentStatus(departmentId);
    }

    @GetMapping("/wards")
    public List<IpWard> listWards() {
        return managementService.listWards();
    }

    @PostMapping("/wards")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpWard createWard(@Valid @RequestBody WardRequest request) {
        return managementService.createWard(request);
    }

    @PutMapping("/wards/{wardId}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpWard updateWard(
        @PathVariable Long wardId,
        @Valid @RequestBody WardRequest request
    ) {
        return managementService.updateWard(wardId, request);
    }

    @PatchMapping("/wards/{wardId}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public IpWard toggleWardStatus(@PathVariable Long wardId) {
        return managementService.toggleWardStatus(wardId);
    }

    @PostMapping("/beds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public WardBed createBed(@Valid @RequestBody BedRequest request) {
        return managementService.createBed(request);
    }

    @PutMapping("/beds/{bedId}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public WardBed updateBed(
        @PathVariable Long bedId,
        @Valid @RequestBody BedRequest request
    ) {
        return managementService.updateBed(bedId, request);
    }

    @PatchMapping("/beds/{bedId}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public WardBed toggleBedStatus(@PathVariable Long bedId) {
        return managementService.toggleBedStatus(bedId);
    }

    @DeleteMapping("/wards/{wardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public void deleteWard(@PathVariable Long wardId) {
        managementService.deleteWard(wardId);
    }

    @DeleteMapping("/beds/{bedId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public void deleteBed(@PathVariable Long bedId) {
        managementService.deleteBed(bedId);
    }
}
