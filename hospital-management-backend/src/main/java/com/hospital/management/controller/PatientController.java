package com.hospital.management.controller;

import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.dto.PatientUpdateRequest;
import com.hospital.management.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('OP_REG')")
    public PatientResponse register(@Valid @RequestBody PatientRequest request) {
        return service.register(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('OP_REG', 'OP_VIEW', 'IP_ADMIT', 'IP_VIEW', 'BILLING_OP', 'BILLING_IP', 'LAB_WORKBENCH', 'LAB_VERIFY', 'OP_REPORTS', 'IP_REPORTS', 'BILLING_REPORTS', 'LAB_REPORTS', 'BULK_OPERATIONS', 'BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public List<PatientResponse> all(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "100") int size
    ) {
        return service.all(page, size);
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyAuthority('OP_REG', 'OP_VIEW', 'OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'IP_ADMIT', 'IP_VIEW', 'BILLING_OP', 'BILLING_IP', 'LAB_WORKBENCH', 'LAB_VERIFY', 'OP_REPORTS', 'IP_REPORTS', 'BILLING_REPORTS', 'LAB_REPORTS', 'BULK_OPERATIONS', 'BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public List<PatientResponse> search(
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "50") int limit
    ) {
        return service.search(query, limit);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('OP_REG', 'OP_VIEW', 'OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'IP_ADMIT', 'IP_VIEW', 'BILLING_OP', 'BILLING_IP', 'LAB_WORKBENCH', 'LAB_VERIFY', 'OP_REPORTS', 'IP_REPORTS', 'BILLING_REPORTS', 'LAB_REPORTS', 'BULK_OPERATIONS', 'BB_VIEW', 'BB_DONOR_COLLECTION', 'BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')")
    public PatientResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('OP_REG')")
    public PatientResponse updatePatient(
        @PathVariable Long id,
        @Valid @RequestBody PatientUpdateRequest request
    ) {
        return service.updatePatient(id, request);
    }

    @PostMapping("/{id}/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('OP_REG')")
    public OldRegistrationResponse addConsultation(
        @PathVariable Long id,
        @Valid @RequestBody ConsultationRequest request
    ) {
        return service.addConsultation(id, request);
    }
}
