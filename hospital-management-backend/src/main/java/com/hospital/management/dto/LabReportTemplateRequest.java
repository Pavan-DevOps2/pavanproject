package com.hospital.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LabReportTemplateRequest(
    @NotBlank(message = "Template code is required")
    @Size(max = 32, message = "Template code must be at most 32 characters")
    String templateCode,

    @NotBlank(message = "Template name is required")
    @Size(max = 140, message = "Template name must be at most 140 characters")
    String templateName,

    @NotBlank(message = "Template type is required")
    String templateType,

    @Min(value = 1, message = "Template version must be at least 1")
    Integer templateVersion,

    @Size(max = 400, message = "Header note must be at most 400 characters")
    String headerNote,

    @Size(max = 600, message = "Footer disclaimer must be at most 600 characters")
    String footerDisclaimer,

    @Size(max = 120, message = "Signatory title must be at most 120 characters")
    String signatoryTitle,

    String technicianSignature,
    String administratorSignature,
    String pathologistSignature,

    Boolean active
) {
    public LabReportTemplateRequest(
        String templateCode,
        String templateName,
        String templateType,
        Integer templateVersion,
        String headerNote,
        String footerDisclaimer,
        String signatoryTitle,
        Boolean active
    ) {
        this(
            templateCode,
            templateName,
            templateType,
            templateVersion,
            headerNote,
            footerDisclaimer,
            signatoryTitle,
            null,
            null,
            null,
            active
        );
    }
}
