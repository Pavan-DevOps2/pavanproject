package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "lab_sample_type",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_sample_code", columnNames = "sampleCode")
    },
    indexes = {
        @Index(name = "idx_lab_sample_name", columnList = "sampleName"),
        @Index(name = "idx_lab_sample_active", columnList = "active")
    }
)
public class LabSampleType extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String sampleCode;

    @Column(nullable = false, length = 120)
    private String sampleName;

    @Column(length = 120)
    private String containerName;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSampleCode() { return sampleCode; }
    public void setSampleCode(String sampleCode) { this.sampleCode = sampleCode; }

    public String getSampleName() { return sampleName; }
    public void setSampleName(String sampleName) { this.sampleName = sampleName; }

    public String getContainerName() { return containerName; }
    public void setContainerName(String containerName) { this.containerName = containerName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
