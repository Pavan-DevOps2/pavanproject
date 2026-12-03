package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabSampleTypeRequest;
import com.hospital.management.dto.LabSampleTypeResponse;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.repository.LabSampleTypeRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LabSampleTypeService {
    private final LabSampleTypeRepository sampleTypeRepository;
    private final LabTestRepository testRepository;
    private final LabTestSampleMappingRepository mappingRepository;

    public LabSampleTypeService(
        LabSampleTypeRepository sampleTypeRepository,
        LabTestRepository testRepository,
        LabTestSampleMappingRepository mappingRepository
    ) {
        this.sampleTypeRepository = sampleTypeRepository;
        this.testRepository = testRepository;
        this.mappingRepository = mappingRepository;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabSampleTypeResponse> list(
        String search,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 200),
            Sort.by(Sort.Order.asc("sampleName"), Sort.Order.asc("sampleCode"))
        );
        Page<LabSampleType> result = sampleTypeRepository.search(trimToNull(search), active, pageable);
        return LabPageResponse.from(result, LabSampleTypeResponse::from);
    }

    @Transactional(readOnly = true)
    public LabSampleTypeResponse getById(Long id) {
        return LabSampleTypeResponse.from(findSampleType(id));
    }

    @Transactional
    public LabSampleTypeResponse create(LabSampleTypeRequest request) {
        String code = request.sampleCode().trim().toUpperCase();
        if (sampleTypeRepository.existsBySampleCodeIgnoreCase(code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Sample code already exists: " + code
            );
        }
        LabSampleType entity = new LabSampleType();
        applyRequest(entity, request, code);
        entity.setActive(request.active() == null || request.active());
        return LabSampleTypeResponse.from(sampleTypeRepository.save(entity));
    }

    @Transactional
    public LabSampleTypeResponse update(Long id, LabSampleTypeRequest request) {
        LabSampleType entity = findSampleType(id);
        String code = request.sampleCode().trim().toUpperCase();
        if (sampleTypeRepository.existsBySampleCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Sample code already exists: " + code
            );
        }
        applyRequest(entity, request, code);
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return LabSampleTypeResponse.from(sampleTypeRepository.save(entity));
    }

    @Transactional
    public LabSampleTypeResponse toggleStatus(Long id) {
        LabSampleType entity = findSampleType(id);
        entity.setActive(!entity.isActive());
        return LabSampleTypeResponse.from(sampleTypeRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        LabSampleType entity = findSampleType(id);
        if (testRepository.existsByDefaultSampleTypeId(id) || mappingRepository.existsBySampleTypeId(id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete sample type because it is mapped to tests. Deactivate it instead."
            );
        }
        sampleTypeRepository.delete(entity);
    }

    private LabSampleType findSampleType(Long id) {
        return sampleTypeRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Sample type not found: " + id
            ));
    }

    private void applyRequest(LabSampleType entity, LabSampleTypeRequest request, String code) {
        entity.setSampleCode(code);
        entity.setSampleName(request.sampleName().trim());
        entity.setContainerName(trimToNull(request.containerName()));
        entity.setDescription(trimToNull(request.description()));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
