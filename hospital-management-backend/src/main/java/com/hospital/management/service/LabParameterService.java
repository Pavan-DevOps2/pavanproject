package com.hospital.management.service;

import com.hospital.management.dto.LabParameterReorderRequest;
import com.hospital.management.dto.LabReferenceRangeRequest;
import com.hospital.management.dto.LabReferenceRangeResponse;
import com.hospital.management.dto.LabTestParameterRequest;
import com.hospital.management.dto.LabTestParameterResponse;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LabParameterService {
    private static final Set<String> VALID_DATA_TYPES = Set.of(
        "NUMERIC",
        "TEXT",
        "BOOLEAN",
        "DROPDOWN"
    );
    private static final Set<String> VALID_GENDERS = Set.of("ALL", "MALE", "FEMALE");

    private final LabTestParameterRepository parameterRepository;
    private final LabReferenceRangeRepository rangeRepository;
    private final LabTestRepository testRepository;

    public LabParameterService(
        LabTestParameterRepository parameterRepository,
        LabReferenceRangeRepository rangeRepository,
        LabTestRepository testRepository
    ) {
        this.parameterRepository = parameterRepository;
        this.rangeRepository = rangeRepository;
        this.testRepository = testRepository;
    }

    @Transactional(readOnly = true)
    public List<LabTestParameterResponse> listByTest(Long testId, boolean includeInactive) {
        if (!testRepository.existsById(testId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId);
        }
        return parameterRepository.findByTestIdOrdered(testId, includeInactive).stream()
            .map(LabTestParameterResponse::from)
            .toList();
    }

    @Transactional
    public LabTestParameterResponse create(Long testId, LabTestParameterRequest request) {
        LabTest test = testRepository.findById(testId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId));
        String code = request.parameterCode().trim().toUpperCase();
        if (parameterRepository.existsByTestIdAndParameterCodeIgnoreCase(testId, code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Parameter code already exists for this test: " + code
            );
        }
        LabTestParameter entity = new LabTestParameter();
        entity.setTest(test);
        applyParameterRequest(entity, request, code, nextDisplayOrder(testId));
        entity.setActive(request.active() == null || request.active());
        return LabTestParameterResponse.from(parameterRepository.save(entity));
    }

    @Transactional
    public LabTestParameterResponse update(Long parameterId, LabTestParameterRequest request) {
        LabTestParameter entity = findParameter(parameterId);
        Long testId = entity.getTest().getId();
        String code = request.parameterCode().trim().toUpperCase();
        if (parameterRepository.existsByTestIdAndParameterCodeIgnoreCaseAndIdNot(testId, code, parameterId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Parameter code already exists for this test: " + code
            );
        }
        applyParameterRequest(entity, request, code, entity.getDisplayOrder());
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return LabTestParameterResponse.from(parameterRepository.save(entity));
    }

    @Transactional
    public LabTestParameterResponse toggleStatus(Long parameterId) {
        LabTestParameter entity = findParameter(parameterId);
        entity.setActive(!entity.isActive());
        return LabTestParameterResponse.from(parameterRepository.save(entity));
    }

    @Transactional
    public List<LabTestParameterResponse> reorder(Long testId, LabParameterReorderRequest request) {
        List<LabTestParameter> existing = parameterRepository.findByTestIdOrdered(testId, true);
        Map<Long, LabTestParameter> byId = new HashMap<>();
        for (LabTestParameter param : existing) {
            byId.put(param.getId(), param);
        }

        int order = 1;
        for (Long paramId : request.orderedParameterIds()) {
            LabTestParameter param = byId.remove(paramId);
            if (param != null) {
                param.setDisplayOrder(order++);
                parameterRepository.save(param);
            }
        }
        for (LabTestParameter remaining : existing) {
            if (byId.containsKey(remaining.getId())) {
                remaining.setDisplayOrder(order++);
                parameterRepository.save(remaining);
            }
        }
        return parameterRepository.findByTestIdOrdered(testId, true).stream()
            .map(LabTestParameterResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<LabReferenceRangeResponse> listRanges(Long parameterId, boolean includeInactive) {
        findParameter(parameterId);
        return rangeRepository.findByParameterIdOrdered(parameterId, includeInactive).stream()
            .map(LabReferenceRangeResponse::from)
            .toList();
    }

    @Transactional
    public LabReferenceRangeResponse createRange(Long parameterId, LabReferenceRangeRequest request) {
        LabTestParameter parameter = findParameter(parameterId);
        validateRangeRequest(request);
        LabReferenceRange range = new LabReferenceRange();
        range.setParameter(parameter);
        applyRangeRequest(range, request);
        range.setActive(request.active() == null || request.active());
        return LabReferenceRangeResponse.from(rangeRepository.save(range));
    }

    @Transactional
    public LabReferenceRangeResponse updateRange(Long rangeId, LabReferenceRangeRequest request) {
        LabReferenceRange range = rangeRepository.findById(rangeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reference range not found: " + rangeId));
        validateRangeRequest(request);
        applyRangeRequest(range, request);
        if (request.active() != null) {
            range.setActive(request.active());
        }
        return LabReferenceRangeResponse.from(rangeRepository.save(range));
    }

    @Transactional
    public LabReferenceRangeResponse toggleRangeStatus(Long rangeId) {
        LabReferenceRange range = rangeRepository.findById(rangeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reference range not found: " + rangeId));
        range.setActive(!range.isActive());
        return LabReferenceRangeResponse.from(rangeRepository.save(range));
    }

    @Transactional
    public void deleteRange(Long rangeId) {
        LabReferenceRange range = rangeRepository.findById(rangeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reference range not found: " + rangeId));
        rangeRepository.delete(range);
    }

    private LabTestParameter findParameter(Long id) {
        return parameterRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parameter not found: " + id));
    }

    private int nextDisplayOrder(Long testId) {
        return parameterRepository.findByTestIdOrdered(testId, true).size() + 1;
    }

    private void applyParameterRequest(
        LabTestParameter entity,
        LabTestParameterRequest request,
        String code,
        int fallbackOrder
    ) {
        String normalizedType = request.dataType().trim().toUpperCase();
        if (!VALID_DATA_TYPES.contains(normalizedType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid dataType. Allowed values: " + VALID_DATA_TYPES
            );
        }
        entity.setParameterCode(code);
        entity.setParameterName(request.parameterName().trim());
        entity.setGroupHeader(trimToNull(request.groupHeader()));
        entity.setUnit(trimToNull(request.unit()));
        entity.setDataType(normalizedType);
        entity.setAllowedOptions(trimToNull(request.allowedOptions()));
        entity.setDecimalPlaces(request.decimalPlaces() != null ? request.decimalPlaces() : 2);
        entity.setDisplayOrder(request.displayOrder() != null ? request.displayOrder() : fallbackOrder);
        entity.setRequired(request.required() == null || request.required());
    }

    private void validateRangeRequest(LabReferenceRangeRequest request) {
        String gender = request.gender().trim().toUpperCase();
        if (!VALID_GENDERS.contains(gender)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid gender scope. Allowed values: " + VALID_GENDERS
            );
        }
        if (request.minAgeDays() != null && request.maxAgeDays() != null
            && request.minAgeDays() > request.maxAgeDays()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Min age (days) cannot exceed max age (days)"
            );
        }
        if (request.normalLow() != null && request.normalHigh() != null
            && request.normalLow().compareTo(request.normalHigh()) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Normal low cannot be greater than normal high"
            );
        }
        if (request.effectiveFrom() != null && request.effectiveTo() != null
            && request.effectiveFrom().isAfter(request.effectiveTo())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Effective from date cannot be after effective to date"
            );
        }
    }

    private void applyRangeRequest(LabReferenceRange range, LabReferenceRangeRequest request) {
        range.setGender(request.gender().trim().toUpperCase());
        range.setMinAgeDays(request.minAgeDays());
        range.setMaxAgeDays(request.maxAgeDays());
        range.setNormalLow(request.normalLow());
        range.setNormalHigh(request.normalHigh());
        range.setCriticalLow(request.criticalLow());
        range.setCriticalHigh(request.criticalHigh());
        range.setDisplayRange(trimToNull(request.displayRange()));
        range.setMethodName(trimToNull(request.methodName()));
        range.setEffectiveFrom(request.effectiveFrom());
        range.setEffectiveTo(request.effectiveTo());
        range.setApplicableConditions(trimToNull(request.applicableConditions()));
        boolean approved = Boolean.TRUE.equals(request.approved());
        range.setApproved(approved);
        range.setApprovedBy(approved ? trimToNull(request.approvedBy()) : null);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
