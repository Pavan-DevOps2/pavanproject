package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_encounter_diagnoses",
    indexes = {
        @Index(name = "idx_mrd_diag_file", columnList = "mrd_file_id"),
        @Index(name = "idx_mrd_diag_icd", columnList = "icdCode")
    }
)
public class MrdEncounterDiagnosis extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mrd_file_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_diag_file"))
    private MrdFileRecord mrdFile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "icd_code_id", foreignKey = @ForeignKey(name = "fk_mrd_diag_icd"))
    private MrdIcdCode icdCodeRef;

    @Column(nullable = false, length = 24)
    private String icdCode;

    @Column(nullable = false, length = 300)
    private String icdTitle;

    @Column(nullable = false, length = 24)
    private String diagnosisType = "PRIMARY";

    @Column(length = 80)
    private String codedBy;

    private LocalDateTime codedAt;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(length = 80)
    private String verifiedBy;

    private LocalDateTime verifiedAt;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MrdFileRecord getMrdFile() { return mrdFile; }
    public void setMrdFile(MrdFileRecord mrdFile) { this.mrdFile = mrdFile; }

    public MrdIcdCode getIcdCodeRef() { return icdCodeRef; }
    public void setIcdCodeRef(MrdIcdCode icdCodeRef) { this.icdCodeRef = icdCodeRef; }

    public String getIcdCode() { return icdCode; }
    public void setIcdCode(String icdCode) { this.icdCode = icdCode; }

    public String getIcdTitle() { return icdTitle; }
    public void setIcdTitle(String icdTitle) { this.icdTitle = icdTitle; }

    public String getDiagnosisType() { return diagnosisType; }
    public void setDiagnosisType(String diagnosisType) { this.diagnosisType = diagnosisType; }

    public String getCodedBy() { return codedBy; }
    public void setCodedBy(String codedBy) { this.codedBy = codedBy; }

    public LocalDateTime getCodedAt() { return codedAt; }
    public void setCodedAt(LocalDateTime codedAt) { this.codedAt = codedAt; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
