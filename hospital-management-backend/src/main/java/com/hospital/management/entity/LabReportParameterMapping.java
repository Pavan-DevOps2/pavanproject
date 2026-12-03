package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_report_parameter_mapping",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_lab_rpt_param",
            columnNames = {"test_report_mapping_id", "parameter_id"}
        )
    },
    indexes = {
        @Index(name = "idx_lab_rpm_trm_order", columnList = "test_report_mapping_id, displayOrder")
    }
)
public class LabReportParameterMapping extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "test_report_mapping_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_lab_rpm_trm")
    )
    private LabTestReportMapping testReportMapping;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parameter_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_rpm_param"))
    private LabTestParameter parameter;

    @Column(nullable = false)
    private Integer displayOrder = 1;

    @Column(nullable = false)
    private boolean visible = true;

    @Column(length = 140)
    private String customLabel;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabTestReportMapping getTestReportMapping() { return testReportMapping; }
    public void setTestReportMapping(LabTestReportMapping testReportMapping) {
        this.testReportMapping = testReportMapping;
    }

    public LabTestParameter getParameter() { return parameter; }
    public void setParameter(LabTestParameter parameter) { this.parameter = parameter; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public String getCustomLabel() { return customLabel; }
    public void setCustomLabel(String customLabel) { this.customLabel = customLabel; }
}
