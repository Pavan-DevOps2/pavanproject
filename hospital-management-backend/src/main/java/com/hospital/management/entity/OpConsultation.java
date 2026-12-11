package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "op_consultations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_consultation_opid", columnNames = "opid")
    },
    indexes = {
        @Index(name = "idx_consult_patient_created", columnList = "patient_id, createdAt, id"),
        @Index(name = "idx_consult_reg_date_source", columnList = "registrationDate, dataSource, registrationType"),
        @Index(name = "idx_consult_reg_date_doc", columnList = "registrationDate, doctor"),
        @Index(name = "idx_consult_reg_date_spec", columnList = "registrationDate, specialization"),
        @Index(name = "idx_consult_created_by", columnList = "createdBy, registrationDate"),
        @Index(name = "idx_consult_created", columnList = "createdAt, id")
    }
)
public class OpConsultation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, unique = true, length = 32)
    private String opid;

    @Column(nullable = false)
    private LocalDate registrationDate;

    @Column(nullable = false)
    private String patientType;

    @Column(nullable = false)
    private String specialization;

    @Column(nullable = false)
    private String doctor;

    @Column(nullable = false)
    private String unitName;

    private String feeType;
    @Column(precision = 10, scale = 2)
    private BigDecimal consultationFee;
    @Column(precision = 10, scale = 2)
    private BigDecimal charity;
    @Column(precision = 10, scale = 2)
    private BigDecimal netAmount;
    private String caseType;

    @Column(length = 16)
    private String registrationType;

    @Column(length = 16)
    private String dataSource;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(length = 80)
    private String createdBy;

    @Column(length = 80)
    private String updatedBy;

    @PrePersist
    void beforeInsert() {
        if (registrationDate == null) registrationDate = LocalDate.now();
        if (dataSource == null) dataSource = "ACTUAL";
        if (createdAt == null) createdAt = LocalDateTime.now();
        String actor = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
        if (createdBy == null || createdBy.isBlank()) createdBy = actor;
        if (updatedBy == null || updatedBy.isBlank()) updatedBy = createdBy;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedBy = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public LocalDate getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDate registrationDate) { this.registrationDate = registrationDate; }

    public String getPatientType() { return patientType; }
    public void setPatientType(String patientType) { this.patientType = patientType; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public String getFeeType() { return feeType; }
    public void setFeeType(String feeType) { this.feeType = feeType; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public BigDecimal getCharity() { return charity; }
    public void setCharity(BigDecimal charity) { this.charity = charity; }

    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }

    public String getCaseType() { return caseType; }
    public void setCaseType(String caseType) { this.caseType = caseType; }

    public String getRegistrationType() { return registrationType; }
    public void setRegistrationType(String registrationType) { this.registrationType = registrationType; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
