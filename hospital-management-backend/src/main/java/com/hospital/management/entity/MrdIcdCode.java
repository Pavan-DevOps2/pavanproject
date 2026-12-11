package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "mrd_icd_codes",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_icd_code", columnNames = "icdCode")
    },
    indexes = {
        @Index(name = "idx_mrd_icd_active", columnList = "active, category"),
        @Index(name = "idx_mrd_icd_title", columnList = "title")
    }
)
public class MrdIcdCode extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 24)
    private String icdCode;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(length = 120)
    private String chapter;

    @Column(nullable = false, length = 32)
    private String category = "DIAGNOSIS";

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIcdCode() { return icdCode; }
    public void setIcdCode(String icdCode) { this.icdCode = icdCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getChapter() { return chapter; }
    public void setChapter(String chapter) { this.chapter = chapter; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
