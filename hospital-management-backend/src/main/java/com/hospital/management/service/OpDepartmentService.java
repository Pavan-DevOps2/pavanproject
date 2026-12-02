package com.hospital.management.service;

import com.hospital.management.dto.OpDepartmentRequest;
import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.repository.OpDepartmentRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OpDepartmentService {
    private record DefaultOpDepartment(
        String name, String code, String doctors, Integer minAge, Integer maxAge
    ) {}

    private static final List<DefaultOpDepartment> DEFAULT_OP_DEPARTMENTS = List.of(
        new DefaultOpDepartment("General Medicine", "GENMED", "Dr. Ramesh Kumar, Dr. Anitha Rao", null, null),
        new DefaultOpDepartment("Cardiology", "CARD", "Dr. Suresh Reddy, Dr. Meera Shah", null, null),
        new DefaultOpDepartment("Orthopedics", "ORTHO", "Dr. Kiran Kumar, Dr. Divya", null, null),
        new DefaultOpDepartment("Pediatrics", "PED", "Dr. Lakshmi, Dr. Arun", null, 14)
    );

    private final OpDepartmentRepository repository;

    public OpDepartmentService(OpDepartmentRepository repository) {
        this.repository = repository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    @Transactional
    public void seedDefaultsIfEmpty() {
        if (repository.count() == 0) {
            List<OpDepartment> defaults = DEFAULT_OP_DEPARTMENTS.stream()
                .map(def -> {
                    OpDepartment d = new OpDepartment();
                    d.setName(def.name());
                    d.setCode(def.code());
                    d.setDoctors(def.doctors());
                    d.setMinAge(def.minAge());
                    d.setMaxAge(def.maxAge());
                    d.setActive(true);
                    return d;
                })
                .toList();
            repository.saveAll(defaults);
        }
    }

    @Transactional(readOnly = true)
    public List<OpDepartmentResponse> list(boolean includeInactive) {
        List<OpDepartment> rows = includeInactive
            ? repository.findAllByOrderByNameAsc()
            : repository.findByActiveTrueOrderByNameAsc();
        return rows.stream().map(OpDepartmentResponse::from).toList();
    }

    @Transactional
    public synchronized OpDepartmentResponse create(OpDepartmentRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "OP department '" + name + "' already exists"
            );
        }
        OpDepartment dept = new OpDepartment();
        applyFields(dept, name, request);
        dept.setActive(request.active() == null || request.active());
        return OpDepartmentResponse.from(repository.save(dept));
    }

    @Transactional
    public synchronized OpDepartmentResponse update(Long id, OpDepartmentRequest request) {
        OpDepartment dept = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP department not found"));
        String name = request.name().trim();
        repository.findByNameIgnoreCase(name)
            .filter(existing -> !existing.getId().equals(id))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "OP department '" + name + "' already exists"
                );
            });
        applyFields(dept, name, request);
        if (request.active() != null) {
            dept.setActive(request.active());
        }
        return OpDepartmentResponse.from(repository.save(dept));
    }

    @Transactional
    public synchronized OpDepartmentResponse toggleStatus(Long id) {
        OpDepartment dept = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP department not found"));
        dept.setActive(!dept.isActive());
        return OpDepartmentResponse.from(repository.save(dept));
    }

    private void applyFields(OpDepartment dept, String name, OpDepartmentRequest request) {
        if (request.minAge() != null && request.maxAge() != null && request.minAge() > request.maxAge()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Min age cannot be greater than max age"
            );
        }
        dept.setName(name);
        String code = trimToNull(request.code());
        dept.setCode(code != null ? code.toUpperCase() : null);
        List<String> parsedDoctors = OpDepartmentResponse.parseDoctors(request.doctors());
        dept.setDoctors(parsedDoctors.isEmpty() ? null : String.join(", ", parsedDoctors));
        dept.setMinAge(request.minAge());
        dept.setMaxAge(request.maxAge());
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
