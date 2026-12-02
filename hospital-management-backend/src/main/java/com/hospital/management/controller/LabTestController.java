package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabTestRequest;
import com.hospital.management.dto.LabTestResponse;
import com.hospital.management.dto.LabTestSampleMappingRequest;
import com.hospital.management.dto.LabTestSampleMappingResponse;
import com.hospital.management.service.LabTestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lab")
@CrossOrigin(origins = "http://localhost:5173")
public class LabTestController {
    private final LabTestService service;

    public LabTestController(LabTestService service) {
        this.service = service;
    }

    @GetMapping("/tests")
    public LabPageResponse<LabTestResponse> listTests(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String testType,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.list(search, departmentId, category, testType, active, page, size);
    }

    @GetMapping("/tests/{id}")
    public LabTestResponse getTest(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping("/tests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestResponse createTest(@Valid @RequestBody LabTestRequest request) {
        return service.create(request);
    }

    @PutMapping("/tests/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestResponse updateTest(
        @PathVariable Long id,
        @Valid @RequestBody LabTestRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/tests/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestResponse toggleTestStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @GetMapping("/tests/{id}/samples")
    public List<LabTestSampleMappingResponse> listSamplesForTest(@PathVariable Long id) {
        return service.listSamplesForTest(id);
    }

    @GetMapping("/test-samples")
    public List<LabTestSampleMappingResponse> listAllSampleMappings(
        @RequestParam(required = false) Long departmentId
    ) {
        return service.listAllSampleMappings(departmentId);
    }

    @PostMapping("/test-samples")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestSampleMappingResponse addSampleMapping(
        @Valid @RequestBody LabTestSampleMappingRequest request
    ) {
        return service.addSampleMapping(request);
    }

    @PatchMapping("/test-samples/{id}/default")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestSampleMappingResponse setDefaultSampleMapping(@PathVariable Long id) {
        return service.setDefaultSampleMapping(id);
    }

    @PatchMapping("/test-samples/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestSampleMappingResponse toggleSampleMappingStatus(@PathVariable Long id) {
        return service.toggleSampleMappingStatus(id);
    }

    @DeleteMapping("/test-samples/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public void deleteSampleMapping(@PathVariable Long id) {
        service.deleteSampleMapping(id);
    }
}
