package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_birth_records",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_birth_reg_no", columnNames = "birthRegNo")
    },
    indexes = {
        @Index(name = "idx_mrd_birth_mother_pmrn", columnList = "motherPmrn"),
        @Index(name = "idx_mrd_birth_dt", columnList = "birthDateTime")
    }
)
public class MrdBirthRecord extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String birthRegNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mother_patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_birth_mother"))
    private Patient motherPatient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_mrd_birth_ip_adm"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String motherPmrn;

    @Column(length = 32)
    private String motherIpid;

    @Column(nullable = false, length = 160)
    private String motherName;

    @Column(length = 160)
    private String fatherName;

    @Column(length = 120)
    private String babyName;

    @Column(nullable = false, length = 16)
    private String babyGender;

    @Column(nullable = false)
    private LocalDateTime birthDateTime;

    @Column(precision = 5, scale = 3)
    private BigDecimal birthWeightKg;

    private Integer apgar1Min;

    private Integer apgar5Min;

    @Column(nullable = false, length = 24)
    private String deliveryType = "NORMAL";

    @Column(length = 120)
    private String attendingDoctor;

    @Column(length = 120)
    private String pediatrician;

    @Column(nullable = false)
    private boolean liveBirth = true;

    @Column(length = 80)
    private String municipalRegNo;

    @Column(nullable = false)
    private boolean certificateIssued = false;

    private LocalDateTime certificateIssuedAt;

    @Column(length = 1000)
    private String remarks;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBirthRegNo() { return birthRegNo; }
    public void setBirthRegNo(String birthRegNo) { this.birthRegNo = birthRegNo; }

    public Patient getMotherPatient() { return motherPatient; }
    public void setMotherPatient(Patient motherPatient) { this.motherPatient = motherPatient; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getMotherPmrn() { return motherPmrn; }
    public void setMotherPmrn(String motherPmrn) { this.motherPmrn = motherPmrn; }

    public String getMotherIpid() { return motherIpid; }
    public void setMotherIpid(String motherIpid) { this.motherIpid = motherIpid; }

    public String getMotherName() { return motherName; }
    public void setMotherName(String motherName) { this.motherName = motherName; }

    public String getFatherName() { return fatherName; }
    public void setFatherName(String fatherName) { this.fatherName = fatherName; }

    public String getBabyName() { return babyName; }
    public void setBabyName(String babyName) { this.babyName = babyName; }

    public String getBabyGender() { return babyGender; }
    public void setBabyGender(String babyGender) { this.babyGender = babyGender; }

    public LocalDateTime getBirthDateTime() { return birthDateTime; }
    public void setBirthDateTime(LocalDateTime birthDateTime) { this.birthDateTime = birthDateTime; }

    public BigDecimal getBirthWeightKg() { return birthWeightKg; }
    public void setBirthWeightKg(BigDecimal birthWeightKg) { this.birthWeightKg = birthWeightKg; }

    public Integer getApgar1Min() { return apgar1Min; }
    public void setApgar1Min(Integer apgar1Min) { this.apgar1Min = apgar1Min; }

    public Integer getApgar5Min() { return apgar5Min; }
    public void setApgar5Min(Integer apgar5Min) { this.apgar5Min = apgar5Min; }

    public String getDeliveryType() { return deliveryType; }
    public void setDeliveryType(String deliveryType) { this.deliveryType = deliveryType; }

    public String getAttendingDoctor() { return attendingDoctor; }
    public void setAttendingDoctor(String attendingDoctor) { this.attendingDoctor = attendingDoctor; }

    public String getPediatrician() { return pediatrician; }
    public void setPediatrician(String pediatrician) { this.pediatrician = pediatrician; }

    public boolean isLiveBirth() { return liveBirth; }
    public void setLiveBirth(boolean liveBirth) { this.liveBirth = liveBirth; }

    public String getMunicipalRegNo() { return municipalRegNo; }
    public void setMunicipalRegNo(String municipalRegNo) { this.municipalRegNo = municipalRegNo; }

    public boolean isCertificateIssued() { return certificateIssued; }
    public void setCertificateIssued(boolean certificateIssued) { this.certificateIssued = certificateIssued; }

    public LocalDateTime getCertificateIssuedAt() { return certificateIssuedAt; }
    public void setCertificateIssuedAt(LocalDateTime certificateIssuedAt) { this.certificateIssuedAt = certificateIssuedAt; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
