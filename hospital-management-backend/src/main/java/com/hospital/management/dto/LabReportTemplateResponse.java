package com.hospital.management.dto;

import com.hospital.management.entity.LabReportTemplate;
import java.time.LocalDateTime;

public record LabReportTemplateResponse(
    Long id,
    String templateCode,
    String templateName,
    String templateType,
    Integer templateVersion,
    String headerNote,
    String footerDisclaimer,
    String signatoryTitle,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static LabReportTemplateResponse from(LabReportTemplate entity) {
        return new LabReportTemplateResponse(
            entity.getId(),
            entity.getTemplateCode(),
            entity.getTemplateName(),
            entity.getTemplateType(),
            entity.getTemplateVersion(),
            entity.getHeaderNote(),
            entity.getFooterDisclaimer(),
            entity.getSignatoryTitle(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
