package com.hospital.management.dto;

import com.hospital.management.entity.LabTestReportMapping;
import java.time.LocalDateTime;
import java.util.List;

public record LabTestReportMappingResponse(
    Long id,
    Long testId,
    String testCode,
    String testName,
    String testType,
    Long templateId,
    String templateCode,
    String templateName,
    String templateType,
    boolean defaultMapping,
    boolean active,
    LocalDateTime updatedAt,
    List<LabReportParameterMappingItem> parameterMappings
) {
    public static LabTestReportMappingResponse from(
        LabTestReportMapping mapping,
        List<LabReportParameterMappingItem> parameters
    ) {
        return new LabTestReportMappingResponse(
            mapping.getId(),
            mapping.getTest().getId(),
            mapping.getTest().getTestCode(),
            mapping.getTest().getTestName(),
            mapping.getTest().getTestType(),
            mapping.getTemplate().getId(),
            mapping.getTemplate().getTemplateCode(),
            mapping.getTemplate().getTemplateName(),
            mapping.getTemplate().getTemplateType(),
            mapping.isDefaultMapping(),
            mapping.isActive(),
            mapping.getUpdatedAt(),
            parameters
        );
    }
}
