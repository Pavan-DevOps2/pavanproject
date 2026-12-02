package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_test_sample_mapping",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_test_sample", columnNames = {"test_id", "sample_type_id"})
    },
    indexes = {
        @Index(name = "idx_lab_tsm_test", columnList = "test_id"),
        @Index(name = "idx_lab_tsm_sample", columnList = "sample_type_id")
    }
)
public class LabTestSampleMapping extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_tsm_test"))
    private LabTest test;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sample_type_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_tsm_sample"))
    private LabSampleType sampleType;

    @Column(nullable = false)
    private boolean defaultSample = false;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabTest getTest() { return test; }
    public void setTest(LabTest test) { this.test = test; }

    public LabSampleType getSampleType() { return sampleType; }
    public void setSampleType(LabSampleType sampleType) { this.sampleType = sampleType; }

    public boolean isDefaultSample() { return defaultSample; }
    public void setDefaultSample(boolean defaultSample) { this.defaultSample = defaultSample; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
