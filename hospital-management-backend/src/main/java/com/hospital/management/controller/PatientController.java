package com.hospital.management.controller;

import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "http://localhost:5173")
public class PatientController {
    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse register(@Valid @RequestBody PatientRequest request) {
        return service.register(request);
    }

    @GetMapping
    public List<PatientResponse> all() {
        return service.all();
    }

    @GetMapping("/search")
    public List<PatientResponse> search(@RequestParam(defaultValue = "") String query) {
        return service.search(query);
    }

    @GetMapping("/{id}")
    public PatientResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping("/{id}/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    public OldRegistrationResponse addConsultation(
        @PathVariable Long id,
        @Valid @RequestBody ConsultationRequest request
    ) {
        return service.addConsultation(id, request);
    }
}
