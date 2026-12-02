package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabReportTemplateRequest;
import com.hospital.management.dto.LabReportTemplateResponse;
import com.hospital.management.dto.LabTestReportMappingRequest;
import com.hospital.management.dto.LabTestReportMappingResponse;
import com.hospital.management.service.LabReportTemplateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lab")
@CrossOrigin(origins = "http://localhost:5173")
public class LabReportTemplateController {
    private final LabReportTemplateService service;

    public LabReportTemplateController(LabReportTemplateService service) {
        this.service = service;
    }

    @GetMapping("/report-templates")
    public LabPageResponse<LabReportTemplateResponse> listTemplates(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String templateType,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listTemplates(search, templateType, active, page, size);
    }

    @PostMapping("/report-templates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReportTemplateResponse createTemplate(
        @Valid @RequestBody LabReportTemplateRequest request
    ) {
        return service.createTemplate(request);
    }

    @PutMapping("/report-templates/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReportTemplateResponse updateTemplate(
        @PathVariable Long id,
        @Valid @RequestBody LabReportTemplateRequest request
    ) {
        return service.updateTemplate(id, request);
    }

    @PatchMapping("/report-templates/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabReportTemplateResponse toggleTemplateStatus(@PathVariable Long id) {
        return service.toggleTemplateStatus(id);
    }

    @GetMapping("/tests/{id}/report-mappings")
    public List<LabTestReportMappingResponse> listMappingsForTest(@PathVariable Long id) {
        return service.listMappingsForTest(id);
    }

    @PostMapping("/test-report-mappings")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestReportMappingResponse createMapping(
        @Valid @RequestBody LabTestReportMappingRequest request
    ) {
        return service.createMapping(request);
    }

    @PutMapping("/test-report-mappings/{id}")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestReportMappingResponse updateMapping(
        @PathVariable Long id,
        @Valid @RequestBody LabTestReportMappingRequest request
    ) {
        return service.updateMapping(id, request);
    }

    @PatchMapping("/test-report-mappings/{id}/status")
    @PreAuthorize("hasAuthority('LAB_MASTERS')")
    public LabTestReportMappingResponse toggleMappingStatus(@PathVariable Long id) {
        return service.toggleMappingStatus(id);
    }
}
