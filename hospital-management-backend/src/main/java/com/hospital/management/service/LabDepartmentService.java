package com.hospital.management.service;

import com.hospital.management.dto.LabDepartmentRequest;
import com.hospital.management.dto.LabDepartmentResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.repository.LabDepartmentRepository;
import com.hospital.management.repository.LabTestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LabDepartmentService {
    private final LabDepartmentRepository departmentRepository;
    private final LabTestRepository testRepository;

    public LabDepartmentService(
        LabDepartmentRepository departmentRepository,
        LabTestRepository testRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.testRepository = testRepository;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabDepartmentResponse> list(
        String search,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 200),
            Sort.by(Sort.Order.asc("displayOrder"), Sort.Order.asc("name"))
        );
        Page<LabDepartment> result = departmentRepository.search(trimToNull(search), active, pageable);
        return LabPageResponse.from(result, LabDepartmentResponse::from);
    }

    @Transactional(readOnly = true)
    public LabDepartmentResponse getById(Long id) {
        return LabDepartmentResponse.from(findDepartment(id));
    }

    @Transactional
    public LabDepartmentResponse create(LabDepartmentRequest request) {
        String code = normalizeCode(request.code());
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Lab department code already exists: " + code
            );
        }
        LabDepartment entity = new LabDepartment();
        applyRequest(entity, request, code);
        entity.setActive(request.active() == null || request.active());
        return LabDepartmentResponse.from(departmentRepository.save(entity));
    }

    @Transactional
    public LabDepartmentResponse update(Long id, LabDepartmentRequest request) {
        LabDepartment entity = findDepartment(id);
        String code = normalizeCode(request.code());
        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Lab department code already exists: " + code
            );
        }
        applyRequest(entity, request, code);
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return LabDepartmentResponse.from(departmentRepository.save(entity));
    }

    @Transactional
    public LabDepartmentResponse toggleStatus(Long id) {
        LabDepartment entity = findDepartment(id);
        entity.setActive(!entity.isActive());
        return LabDepartmentResponse.from(departmentRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        LabDepartment entity = findDepartment(id);
        if (testRepository.existsByDepartmentId(id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete lab department because it is mapped to tests. Deactivate it instead."
            );
        }
        departmentRepository.delete(entity);
    }

    private LabDepartment findDepartment(Long id) {
        return departmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Lab department not found: " + id
            ));
    }

    private void applyRequest(LabDepartment entity, LabDepartmentRequest request, String code) {
        entity.setCode(code);
        entity.setName(request.name().trim());
        entity.setDescription(trimToNull(request.description()));
        entity.setDisplayOrder(request.displayOrder() != null ? request.displayOrder() : 1);
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
