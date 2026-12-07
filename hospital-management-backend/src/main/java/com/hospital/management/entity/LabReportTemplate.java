package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_report_template",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_template_code", columnNames = "templateCode")
    },
    indexes = {
        @Index(name = "idx_lab_template_type", columnList = "templateType"),
        @Index(name = "idx_lab_template_active", columnList = "active")
    }
)
public class LabReportTemplate extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String templateCode;

    @Column(nullable = false, length = 140)
    private String templateName;

    @Column(nullable = false, length = 24)
    private String templateType = "PARAMETER";

    @Column(nullable = false)
    private Integer templateVersion = 1;

    @Column(length = 400)
    private String headerNote;

    @Column(length = 600)
    private String footerDisclaimer;

    @Column(length = 120)
    private String signatoryTitle = "Consultant Pathologist";

    @Lob
    private String technicianSignature;

    @Lob
    private String administratorSignature;

    @Lob
    private String pathologistSignature;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getTemplateType() { return templateType; }
    public void setTemplateType(String templateType) { this.templateType = templateType; }

    public Integer getTemplateVersion() { return templateVersion; }
    public void setTemplateVersion(Integer templateVersion) { this.templateVersion = templateVersion; }

    public String getHeaderNote() { return headerNote; }
    public void setHeaderNote(String headerNote) { this.headerNote = headerNote; }

    public String getFooterDisclaimer() { return footerDisclaimer; }
    public void setFooterDisclaimer(String footerDisclaimer) { this.footerDisclaimer = footerDisclaimer; }

    public String getSignatoryTitle() { return signatoryTitle; }
    public void setSignatoryTitle(String signatoryTitle) { this.signatoryTitle = signatoryTitle; }

    public String getTechnicianSignature() { return technicianSignature; }
    public void setTechnicianSignature(String technicianSignature) { this.technicianSignature = technicianSignature; }

    public String getAdministratorSignature() { return administratorSignature; }
    public void setAdministratorSignature(String administratorSignature) { this.administratorSignature = administratorSignature; }

    public String getPathologistSignature() { return pathologistSignature; }
    public void setPathologistSignature(String pathologistSignature) { this.pathologistSignature = pathologistSignature; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
