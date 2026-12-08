package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "rad_report_template",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_rad_tpl_code", columnNames = "templateCode")
    },
    indexes = {
        @Index(name = "idx_rad_tpl_modality_type", columnList = "modalityType"),
        @Index(name = "idx_rad_tpl_active", columnList = "active")
    }
)
public class RadiologyReportTemplate extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String templateCode;

    @Column(nullable = false, length = 140)
    private String templateName;

    @Column(nullable = false, length = 24)
    private String modalityType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_id", foreignKey = @ForeignKey(name = "fk_rad_tpl_study"))
    private RadiologyStudy study;

    @Column(length = 600)
    private String defaultTechnique;

    @Column(nullable = false, length = 4000)
    private String defaultFindings;

    @Column(nullable = false, length = 2000)
    private String defaultImpression;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getModalityType() { return modalityType; }
    public void setModalityType(String modalityType) { this.modalityType = modalityType; }

    public RadiologyStudy getStudy() { return study; }
    public void setStudy(RadiologyStudy study) { this.study = study; }

    public String getDefaultTechnique() { return defaultTechnique; }
    public void setDefaultTechnique(String defaultTechnique) { this.defaultTechnique = defaultTechnique; }

    public String getDefaultFindings() { return defaultFindings; }
    public void setDefaultFindings(String defaultFindings) { this.defaultFindings = defaultFindings; }

    public String getDefaultImpression() { return defaultImpression; }
    public void setDefaultImpression(String defaultImpression) { this.defaultImpression = defaultImpression; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
