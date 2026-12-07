package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabReportParameterMappingItem;
import com.hospital.management.dto.LabReportTemplateRequest;
import com.hospital.management.dto.LabReportTemplateResponse;
import com.hospital.management.dto.LabTestReportMappingRequest;
import com.hospital.management.dto.LabTestReportMappingResponse;
import com.hospital.management.entity.LabReportParameterMapping;
import com.hospital.management.entity.LabReportTemplate;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.LabTestReportMapping;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabReportTemplateRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LabReportTemplateService {
    private static final Set<String> VALID_TEMPLATE_TYPES = Set.of(
        "PARAMETER",
        "CULTURE",
        "DESCRIPTIVE",
        "GENERIC"
    );

    private final LabReportTemplateRepository templateRepository;
    private final LabTestReportMappingRepository reportMappingRepository;
    private final LabReportParameterMappingRepository paramMappingRepository;
    private final LabTestRepository testRepository;
    private final LabTestParameterRepository parameterRepository;

    public LabReportTemplateService(
        LabReportTemplateRepository templateRepository,
        LabTestReportMappingRepository reportMappingRepository,
        LabReportParameterMappingRepository paramMappingRepository,
        LabTestRepository testRepository,
        LabTestParameterRepository parameterRepository
    ) {
        this.templateRepository = templateRepository;
        this.reportMappingRepository = reportMappingRepository;
        this.paramMappingRepository = paramMappingRepository;
        this.testRepository = testRepository;
        this.parameterRepository = parameterRepository;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabReportTemplateResponse> listTemplates(
        String search,
        String templateType,
        Boolean active,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 200),
            Sort.by(Sort.Order.asc("templateCode"), Sort.Order.asc("templateName"))
        );
        Page<LabReportTemplate> result = templateRepository.search(
            trimToNull(search),
            trimToNull(templateType),
            active,
            pageable
        );
        return LabPageResponse.from(result, LabReportTemplateResponse::from);
    }

    @Transactional
    public LabReportTemplateResponse createTemplate(LabReportTemplateRequest request) {
        String code = request.templateCode().trim().toUpperCase();
        if (templateRepository.existsByTemplateCodeIgnoreCase(code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Report template code already exists: " + code
            );
        }
        LabReportTemplate entity = new LabReportTemplate();
        applyTemplateRequest(entity, request, code);
        entity.setActive(request.active() == null || request.active());
        return LabReportTemplateResponse.from(templateRepository.save(entity));
    }

    @Transactional
    public LabReportTemplateResponse updateTemplate(Long id, LabReportTemplateRequest request) {
        LabReportTemplate entity = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report template not found: " + id));
        String code = request.templateCode().trim().toUpperCase();
        if (templateRepository.existsByTemplateCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Report template code already exists: " + code
            );
        }
        applyTemplateRequest(entity, request, code);
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return LabReportTemplateResponse.from(templateRepository.save(entity));
    }

    @Transactional
    public LabReportTemplateResponse toggleTemplateStatus(Long id) {
        LabReportTemplate entity = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report template not found: " + id));
        entity.setActive(!entity.isActive());
        return LabReportTemplateResponse.from(templateRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<LabTestReportMappingResponse> listMappingsForTest(Long testId) {
        if (!testRepository.existsById(testId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId);
        }
        return reportMappingRepository.findByTestIdDetailed(testId).stream()
            .map(this::toResponseWithParameters)
            .toList();
    }

    @Transactional
    public LabTestReportMappingResponse createMapping(LabTestReportMappingRequest request) {
        LabTest test = testRepository.findById(request.testId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found"));
        LabReportTemplate template = templateRepository.findById(request.templateId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report template not found"));

        validateTypeCompatibility(test, template);

        if (reportMappingRepository.existsByTestIdAndTemplateId(test.getId(), template.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This report template is already mapped to test " + test.getTestCode()
            );
        }

        boolean isDefault = Boolean.TRUE.equals(request.defaultMapping());
        if (isDefault) {
            clearDefaultMappingFlag(test.getId());
        }

        LabTestReportMapping mapping = new LabTestReportMapping();
        mapping.setTest(test);
        mapping.setTemplate(template);
        mapping.setDefaultMapping(isDefault);
        mapping.setActive(request.active() == null || request.active());
        LabTestReportMapping saved = reportMappingRepository.save(mapping);

        saveParameterMappings(saved, test.getId(), request.parameterMappings());
        return toResponseWithParameters(reportMappingRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public LabTestReportMappingResponse updateMapping(Long mappingId, LabTestReportMappingRequest request) {
        LabTestReportMapping mapping = reportMappingRepository.findDetailedById(mappingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test report mapping not found"));

        LabTest test = mapping.getTest();
        LabReportTemplate template = templateRepository.findById(request.templateId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report template not found"));

        validateTypeCompatibility(test, template);

        if (!mapping.getTemplate().getId().equals(template.getId())
            && reportMappingRepository.existsByTestIdAndTemplateId(test.getId(), template.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This report template is already mapped to test " + test.getTestCode()
            );
        }

        boolean isDefault = Boolean.TRUE.equals(request.defaultMapping());
        if (isDefault) {
            clearDefaultMappingFlag(test.getId());
        }

        mapping.setTemplate(template);
        mapping.setDefaultMapping(isDefault);
        if (request.active() != null) {
            mapping.setActive(request.active());
        }
        LabTestReportMapping saved = reportMappingRepository.save(mapping);

        if (request.parameterMappings() != null) {
            saveParameterMappings(saved, test.getId(), request.parameterMappings());
        }
        return toResponseWithParameters(reportMappingRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public LabTestReportMappingResponse toggleMappingStatus(Long mappingId) {
        LabTestReportMapping mapping = reportMappingRepository.findDetailedById(mappingId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test report mapping not found"));
        mapping.setActive(!mapping.isActive());
        if (!mapping.isActive()) {
            mapping.setDefaultMapping(false);
        }
        LabTestReportMapping saved = reportMappingRepository.save(mapping);
        return toResponseWithParameters(saved);
    }

    private void saveParameterMappings(
        LabTestReportMapping mapping,
        Long testId,
        List<LabReportParameterMappingItem> items
    ) {
        paramMappingRepository.deleteByTestReportMappingId(mapping.getId());
        paramMappingRepository.flush();

        List<LabTestParameter> testParams = parameterRepository.findByTestIdOrdered(testId, true);
        Map<Long, LabTestParameter> paramById = new HashMap<>();
        for (LabTestParameter p : testParams) {
            paramById.put(p.getId(), p);
        }

        List<LabReportParameterMapping> toSave = new ArrayList<>();
        if (items == null || items.isEmpty()) {
            int order = 1;
            for (LabTestParameter param : testParams) {
                LabReportParameterMapping rpm = new LabReportParameterMapping();
                rpm.setTestReportMapping(mapping);
                rpm.setParameter(param);
                rpm.setDisplayOrder(param.getDisplayOrder() != null ? param.getDisplayOrder() : order++);
                rpm.setVisible(param.isActive());
                toSave.add(rpm);
            }
        } else {
            int fallbackOrder = 1;
            for (LabReportParameterMappingItem item : items) {
                LabTestParameter param = paramById.get(item.parameterId());
                if (param == null) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Parameter " + item.parameterId() + " does not belong to test " + mapping.getTest().getTestCode()
                    );
                }
                LabReportParameterMapping rpm = new LabReportParameterMapping();
                rpm.setTestReportMapping(mapping);
                rpm.setParameter(param);
                rpm.setDisplayOrder(item.displayOrder() != null ? item.displayOrder() : fallbackOrder++);
                rpm.setVisible(item.visible() == null || item.visible());
                rpm.setCustomLabel(trimToNull(item.customLabel()));
                toSave.add(rpm);
            }
        }
        if (!toSave.isEmpty()) {
            paramMappingRepository.saveAll(toSave);
        }
    }

    private LabTestReportMappingResponse toResponseWithParameters(LabTestReportMapping mapping) {
        List<LabReportParameterMappingItem> params = paramMappingRepository
            .findByTestReportMappingIdOrdered(mapping.getId())
            .stream()
            .map(LabReportParameterMappingItem::from)
            .toList();
        return LabTestReportMappingResponse.from(mapping, params);
    }

    private void validateTypeCompatibility(LabTest test, LabReportTemplate template) {
        String testType = test.getTestType();
        String tplType = template.getTemplateType();
        if ("GENERIC".equalsIgnoreCase(tplType)) {
            return;
        }
        boolean compatible = switch (testType) {
            case "CULTURE" -> "CULTURE".equalsIgnoreCase(tplType);
            case "DESCRIPTIVE" -> "DESCRIPTIVE".equalsIgnoreCase(tplType);
            case "SINGLE", "MULTI_PARAMETER" -> "PARAMETER".equalsIgnoreCase(tplType);
            default -> false;
        };
        if (!compatible) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Report template type " + tplType + " is not compatible with test type " + testType
            );
        }
    }

    private void clearDefaultMappingFlag(Long testId) {
        for (LabTestReportMapping item : reportMappingRepository.findByTestIdDetailed(testId)) {
            if (item.isDefaultMapping()) {
                item.setDefaultMapping(false);
                reportMappingRepository.save(item);
            }
        }
    }

    private void applyTemplateRequest(
        LabReportTemplate entity,
        LabReportTemplateRequest request,
        String code
    ) {
        String normalizedType = request.templateType().trim().toUpperCase();
        if (!VALID_TEMPLATE_TYPES.contains(normalizedType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid templateType. Allowed values: " + VALID_TEMPLATE_TYPES
            );
        }
        entity.setTemplateCode(code);
        entity.setTemplateName(request.templateName().trim());
        entity.setTemplateType(normalizedType);
        entity.setTemplateVersion(request.templateVersion() != null ? request.templateVersion() : 1);
        entity.setHeaderNote(trimToNull(request.headerNote()));
        entity.setFooterDisclaimer(trimToNull(request.footerDisclaimer()));
        entity.setSignatoryTitle(trimToNull(request.signatoryTitle()));
        entity.setTechnicianSignature(validateSignature(request.technicianSignature(), "Entered By Technician"));
        entity.setAdministratorSignature(validateSignature(request.administratorSignature(), "Hospital Administrator"));
        entity.setPathologistSignature(validateSignature(request.pathologistSignature(), "Verified By Pathologist"));
    }

    private String validateSignature(String raw, String roleLabel) {
        String trimmed = trimToNull(raw);
        if (trimmed == null) return null;
        if (!trimmed.startsWith("data:image/")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                roleLabel + " signature must be a valid image upload"
            );
        }
        if (trimmed.length() > 1_500_000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                roleLabel + " signature image is too large"
            );
        }
        return trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
