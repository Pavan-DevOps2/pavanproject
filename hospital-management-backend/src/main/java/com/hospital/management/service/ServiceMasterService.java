package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.ServiceCategoryResponse;
import com.hospital.management.dto.ServiceMasterRequest;
import com.hospital.management.dto.ServiceMasterResponse;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ServiceMasterService {
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceMasterRepository serviceRepository;
    private final LabTestRepository labTestRepository;
    private ObjectProvider<RadiologyStudyRepository> radiologyStudyRepositoryProvider;
    private JdbcTemplate jdbcTemplate;

    public ServiceMasterService(
        ServiceCategoryRepository categoryRepository,
        ServiceMasterRepository serviceRepository,
        LabTestRepository labTestRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.labTestRepository = labTestRepository;
    }

    @Autowired(required = false)
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Autowired(required = false)
    public void setRadiologyStudyRepositoryProvider(ObjectProvider<RadiologyStudyRepository> radiologyStudyRepositoryProvider) {
        this.radiologyStudyRepositoryProvider = radiologyStudyRepositoryProvider;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfillDefaultFeeType() {
        if (jdbcTemplate == null) return;
        try {
            jdbcTemplate.update(
                "UPDATE service_master SET fee_type = 'Cash' WHERE fee_type IS NULL OR TRIM(fee_type) = ''"
            );
        } catch (Exception ignored) {
            // Safe fallback on non-MySQL or unit-test environments
        }
    }

    @Transactional(readOnly = true)
    public List<String> listFeeTypes() {
        Map<String, String> seen = new LinkedHashMap<>();
        for (String d : List.of("Cash", "Credit", "Insurance", "Free")) {
            seen.putIfAbsent(d.toLowerCase(), d);
        }
        for (String existing : serviceRepository.findDistinctFeeTypes()) {
            String trimmed = trimToNull(existing);
            if (trimmed != null) {
                seen.putIfAbsent(trimmed.toLowerCase(), trimmed);
            }
        }
        return List.copyOf(seen.values());
    }

    @Transactional(readOnly = true)
    public List<ServiceCategoryResponse> listCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
            .map(ServiceCategoryResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public LabPageResponse<ServiceMasterResponse> listServices(
        String search,
        Long categoryId,
        String feeType,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 300),
            Sort.by(Sort.Order.asc("code"), Sort.Order.asc("name"))
        );
        Page<ServiceMaster> result = serviceRepository.search(
            trimToNull(search),
            categoryId,
            trimToNull(feeType),
            active,
            pageable
        );
        return LabPageResponse.from(result, ServiceMasterResponse::from);
    }

    @Transactional
    public ServiceMasterResponse create(ServiceMasterRequest request) {
        String code = request.code().trim().toUpperCase();
        if (serviceRepository.existsByCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Service code already exists: " + code);
        }
        ServiceMaster entity = new ServiceMaster();
        applyRequest(entity, request, code);
        entity.setActive(request.active() == null || request.active());
        ServiceMaster saved = serviceRepository.save(entity);
        return ServiceMasterResponse.from(serviceRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public ServiceMasterResponse update(Long id, ServiceMasterRequest request) {
        ServiceMaster entity = serviceRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found: " + id));
        String code = request.code().trim().toUpperCase();
        if (serviceRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Service code already exists: " + code);
        }
        applyRequest(entity, request, code);
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        ServiceMaster saved = serviceRepository.save(entity);
        return ServiceMasterResponse.from(serviceRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public ServiceMasterResponse toggleStatus(Long id) {
        ServiceMaster entity = serviceRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found: " + id));
        entity.setActive(!entity.isActive());
        return ServiceMasterResponse.from(serviceRepository.save(entity));
    }

    @Transactional
    public int syncLabTestsToServices() {
        ServiceCategory labCat = categoryRepository.findByCodeIgnoreCase("LAB")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "LAB service category missing"));
        List<LabTest> tests = labTestRepository.findAll();
        int created = 0;
        for (LabTest test : tests) {
            if (serviceRepository.findByLabTestId(test.getId()).isPresent()) {
                continue;
            }
            String svcCode = "LAB-" + test.getTestCode();
            if (serviceRepository.existsByCodeIgnoreCase(svcCode)) {
                continue;
            }
            BigDecimal base = test.getTestPrice() != null ? test.getTestPrice() : BigDecimal.ZERO;
            ServiceMaster s = new ServiceMaster();
            s.setCode(svcCode);
            s.setName(test.getTestName());
            s.setCategory(labCat);
            s.setLabTest(test);
            s.setOpRate(base);
            s.setIpGeneralRate(base);
            s.setIpSpecialRate(base.multiply(new BigDecimal("1.15")).setScale(2, RoundingMode.HALF_UP));
            s.setIpIcuRate(base.multiply(new BigDecimal("1.30")).setScale(2, RoundingMode.HALF_UP));
            s.setTaxPercent(BigDecimal.ZERO);
            s.setFeeType("Cash");
            s.setActive(test.isActive());
            serviceRepository.save(s);
            created++;
        }
        return created;
    }

    private void applyRequest(ServiceMaster entity, ServiceMasterRequest request, String code) {
        ServiceCategory category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service category not found"));
        LabTest labTest = null;
        if (request.labTestId() != null) {
            labTest = labTestRepository.findById(request.labTestId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found"));
        }
        RadiologyStudy radStudy = null;
        if (request.radiologyStudyId() != null && radiologyStudyRepositoryProvider != null) {
            RadiologyStudyRepository radRepo = radiologyStudyRepositoryProvider.getIfAvailable();
            if (radRepo != null) {
                radStudy = radRepo.findById(request.radiologyStudyId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found"));
            }
        }
        entity.setCode(code);
        entity.setName(request.name().trim());
        entity.setCategory(category);
        entity.setLabTest(labTest);
        entity.setRadiologyStudy(radStudy);
        entity.setOpRate(request.opRate());
        entity.setIpGeneralRate(request.ipGeneralRate());
        entity.setIpSpecialRate(request.ipSpecialRate());
        entity.setIpIcuRate(request.ipIcuRate());
        entity.setTaxPercent(request.taxPercent() != null ? request.taxPercent() : BigDecimal.ZERO);
        entity.setFeeType(trimToNull(request.feeType()) != null ? request.feeType().trim() : "Cash");
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
