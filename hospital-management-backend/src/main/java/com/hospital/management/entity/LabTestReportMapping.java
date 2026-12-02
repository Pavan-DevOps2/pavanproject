package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_test_report_mapping",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_test_template", columnNames = {"test_id", "template_id"})
    },
    indexes = {
        @Index(name = "idx_lab_trm_test", columnList = "test_id")
    }
)
public class LabTestReportMapping extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_trm_test"))
    private LabTest test;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_trm_template"))
    private LabReportTemplate template;

    @Column(nullable = false)
    private boolean defaultMapping = false;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabTest getTest() { return test; }
    public void setTest(LabTest test) { this.test = test; }

    public LabReportTemplate getTemplate() { return template; }
    public void setTemplate(LabReportTemplate template) { this.template = template; }

    public boolean isDefaultMapping() { return defaultMapping; }
    public void setDefaultMapping(boolean defaultMapping) { this.defaultMapping = defaultMapping; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
