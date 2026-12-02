package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabTestRequest;
import com.hospital.management.dto.LabTestResponse;
import com.hospital.management.dto.LabTestSampleMappingRequest;
import com.hospital.management.dto.LabTestSampleMappingResponse;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestSampleMapping;
import com.hospital.management.repository.LabDepartmentRepository;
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

import java.util.List;
import java.util.Set;

@Service
public class LabTestService {
    private static final Set<String> VALID_TEST_TYPES = Set.of(
        "SINGLE",
        "MULTI_PARAMETER",
        "CULTURE",
        "DESCRIPTIVE"
    );

    private final LabTestRepository testRepository;
    private final LabDepartmentRepository departmentRepository;
    private final LabSampleTypeRepository sampleTypeRepository;
    private final LabTestSampleMappingRepository sampleMappingRepository;

    public LabTestService(
        LabTestRepository testRepository,
        LabDepartmentRepository departmentRepository,
        LabSampleTypeRepository sampleTypeRepository,
        LabTestSampleMappingRepository sampleMappingRepository
    ) {
        this.testRepository = testRepository;
        this.departmentRepository = departmentRepository;
        this.sampleTypeRepository = sampleTypeRepository;
        this.sampleMappingRepository = sampleMappingRepository;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabTestResponse> list(
        String search,
        Long departmentId,
        String category,
        String testType,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 200),
            Sort.by(Sort.Order.asc("testCode"), Sort.Order.asc("testName"))
        );
        Page<LabTest> result = testRepository.search(
            trimToNull(search),
            departmentId,
            trimToNull(category),
            trimToNull(testType),
            active,
            pageable
        );
        return LabPageResponse.from(result, LabTestResponse::from);
    }

    @Transactional(readOnly = true)
    public LabTestResponse getById(Long id) {
        LabTest entity = testRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + id));
        return LabTestResponse.from(entity);
    }

    @Transactional
    public LabTestResponse create(LabTestRequest request) {
        String code = request.testCode().trim().toUpperCase();
        if (testRepository.existsByTestCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Test code already exists: " + code);
        }
        LabTest entity = new LabTest();
        applyRequest(entity, request, code);
        entity.setActive(request.active() == null || request.active());
        LabTest saved = testRepository.save(entity);
        syncDefaultSampleMapping(saved, saved.getDefaultSampleType());
        return LabTestResponse.from(testRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public LabTestResponse update(Long id, LabTestRequest request) {
        LabTest entity = testRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + id));
        String code = request.testCode().trim().toUpperCase();
        if (testRepository.existsByTestCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Test code already exists: " + code);
        }
        applyRequest(entity, request, code);
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        LabTest saved = testRepository.save(entity);
        syncDefaultSampleMapping(saved, saved.getDefaultSampleType());
        return LabTestResponse.from(testRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public LabTestResponse toggleStatus(Long id) {
        LabTest entity = testRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + id));
        entity.setActive(!entity.isActive());
        return LabTestResponse.from(testRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<LabTestSampleMappingResponse> listSamplesForTest(Long testId) {
        ensureTestExists(testId);
        return sampleMappingRepository.findByTestIdDetailed(testId).stream()
            .map(LabTestSampleMappingResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<LabTestSampleMappingResponse> listAllSampleMappings(Long departmentId) {
        return sampleMappingRepository.findAllDetailed(departmentId).stream()
            .map(LabTestSampleMappingResponse::from)
            .toList();
    }

    @Transactional
    public LabTestSampleMappingResponse addSampleMapping(LabTestSampleMappingRequest request) {
        LabTest test = testRepository.findDetailedById(request.testId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found"));
        LabSampleType sampleType = sampleTypeRepository.findById(request.sampleTypeId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sample type not found"));

        if (sampleMappingRepository.existsByTestIdAndSampleTypeId(test.getId(), sampleType.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This sample type is already mapped to test " + test.getTestCode()
            );
        }

        boolean isDefault = Boolean.TRUE.equals(request.defaultSample());
        if (isDefault) {
            clearDefaultSampleFlag(test.getId());
            test.setDefaultSampleType(sampleType);
            testRepository.save(test);
        }

        LabTestSampleMapping mapping = new LabTestSampleMapping();
        mapping.setTest(test);
        mapping.setSampleType(sampleType);
        mapping.setDefaultSample(isDefault);
        mapping.setActive(request.active() == null || request.active());
        return LabTestSampleMappingResponse.from(sampleMappingRepository.save(mapping));
    }

    @Transactional
    public LabTestSampleMappingResponse setDefaultSampleMapping(Long mappingId) {
        LabTestSampleMapping mapping = sampleMappingRepository.findById(mappingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sample mapping not found"));
        clearDefaultSampleFlag(mapping.getTest().getId());
        mapping.setDefaultSample(true);
        mapping.setActive(true);
        LabTest test = mapping.getTest();
        test.setDefaultSampleType(mapping.getSampleType());
        testRepository.save(test);
        return LabTestSampleMappingResponse.from(sampleMappingRepository.save(mapping));
    }

    @Transactional
    public LabTestSampleMappingResponse toggleSampleMappingStatus(Long mappingId) {
        LabTestSampleMapping mapping = sampleMappingRepository.findById(mappingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sample mapping not found"));
        mapping.setActive(!mapping.isActive());
        if (!mapping.isActive() && mapping.isDefaultSample()) {
            mapping.setDefaultSample(false);
            LabTest test = mapping.getTest();
            test.setDefaultSampleType(null);
            testRepository.save(test);
        }
        return LabTestSampleMappingResponse.from(sampleMappingRepository.save(mapping));
    }

    @Transactional
    public void deleteSampleMapping(Long mappingId) {
        LabTestSampleMapping mapping = sampleMappingRepository.findById(mappingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sample mapping not found"));
        if (mapping.isDefaultSample()) {
            LabTest test = mapping.getTest();
            test.setDefaultSampleType(null);
            testRepository.save(test);
        }
        sampleMappingRepository.delete(mapping);
    }

    private void syncDefaultSampleMapping(LabTest test, LabSampleType defaultSample) {
        if (defaultSample == null) return;
        clearDefaultSampleFlag(test.getId());
        LabTestSampleMapping mapping = sampleMappingRepository
            .findByTestIdAndSampleTypeId(test.getId(), defaultSample.getId())
            .orElseGet(() -> {
                LabTestSampleMapping m = new LabTestSampleMapping();
                m.setTest(test);
                m.setSampleType(defaultSample);
                m.setActive(true);
                return m;
            });
        mapping.setDefaultSample(true);
        mapping.setActive(true);
        sampleMappingRepository.save(mapping);
    }

    private void clearDefaultSampleFlag(Long testId) {
        List<LabTestSampleMapping> existing = sampleMappingRepository.findByTestIdDetailed(testId);
        for (LabTestSampleMapping item : existing) {
            if (item.isDefaultSample()) {
                item.setDefaultSample(false);
                sampleMappingRepository.save(item);
            }
        }
    }

    private void ensureTestExists(Long testId) {
        if (!testRepository.existsById(testId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId);
        }
    }

    private void applyRequest(LabTest entity, LabTestRequest request, String code) {
        LabDepartment dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        String normalizedType = request.testType().trim().toUpperCase();
        if (!VALID_TEST_TYPES.contains(normalizedType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid testType. Allowed values: " + VALID_TEST_TYPES
            );
        }
        LabSampleType defaultSample = null;
        if (request.defaultSampleTypeId() != null) {
            defaultSample = sampleTypeRepository.findById(request.defaultSampleTypeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Default sample type not found"));
        }

        entity.setTestCode(code);
        entity.setTestName(request.testName().trim());
        entity.setDepartment(dept);
        entity.setTestCategory(trimToNull(request.testCategory()));
        entity.setTestType(normalizedType);
        entity.setDefaultSampleType(defaultSample);
        entity.setTatHours(request.tatHours());
        entity.setTestPrice(request.testPrice());
        entity.setOutsourced(Boolean.TRUE.equals(request.outsourced()));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
