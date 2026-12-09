package com.hospital.management.controller;

import com.hospital.management.dto.ModelCaseDtos.*;
import com.hospital.management.service.ModelCaseSheetExecutionService;
import com.hospital.management.service.ModelCaseSheetService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ip/model-case-sheets")
@PreAuthorize("hasAuthority('BULK_OPERATIONS')")
public class ModelCaseSheetController {

    private final ModelCaseSheetService service;
    private ModelCaseSheetExecutionService executionService;

    public ModelCaseSheetController(ModelCaseSheetService service) {
        this.service = service;
    }

    @Autowired(required = false)
    public void setExecutionService(ModelCaseSheetExecutionService executionService) {
        this.executionService = executionService;
    }

    @GetMapping
    public List<CaseSheetResponse> list(
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) Boolean activeOnly
    ) {
        return service.listAll(specialization, activeOnly);
    }

    @GetMapping("/options")
    public CaseSheetOptionsResponse options() {
        return service.getOptions();
    }

    @GetMapping("/lab-tests/{testId}/template")
    public LabTestTemplateResponse labTestTemplate(@PathVariable Long testId) {
        return service.getLabTestTemplate(testId);
    }

    @GetMapping("/match-preview")
    public MatchPreviewResponse matchPreview(
        @RequestParam(required = false) String specialization,
        @RequestParam String gender,
        @RequestParam Integer age
    ) {
        return service.matchPreview(specialization, gender, age);
    }

    @GetMapping("/{id}")
    public CaseSheetResponse get(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CaseSheetResponse create(@Valid @RequestBody CaseSheetRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public CaseSheetResponse update(@PathVariable Long id, @Valid @RequestBody CaseSheetRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/toggle")
    public CaseSheetResponse toggle(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/system-patients")
    public List<SystemPatientCandidateResponse> listSystemPatients(@PathVariable Long id) {
        return executionService.listSystemPatientsForCaseSheet(id);
    }

    @PostMapping("/{id}/assign-system-patients")
    public AssignSystemPatientsResponse assignToSystemPatients(
        @PathVariable Long id,
        @Valid @RequestBody AssignSystemPatientsRequest request
    ) {
        return executionService.assignCaseSheetToSystemPatients(
            id,
            request.ipids(),
            Boolean.TRUE.equals(request.runTillDischargeNow())
        );
    }

    @PostMapping("/admissions/{ipid}/run-till-discharge")
    public AssignSystemPatientsResponse runPatientTillDischarge(@PathVariable String ipid) {
        return executionService.runPatientTillDischargeNow(ipid);
    }
}
