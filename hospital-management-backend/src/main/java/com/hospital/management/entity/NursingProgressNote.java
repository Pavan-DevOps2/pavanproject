package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "nursing_progress_notes",
    indexes = {
        @Index(name = "idx_npn_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_npn_ipid", columnList = "ipid"),
        @Index(name = "idx_npn_dt", columnList = "recordedAt")
    }
)
public class NursingProgressNote extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_npn_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 24)
    private String noteType = "DAR";

    @Column(length = 1200)
    private String dataText;

    @Column(length = 1200)
    private String actionText;

    @Column(length = 1200)
    private String responseText;

    private Integer morseFallScore;
    private Integer bradenScore;

    @Column(length = 80)
    private String recordedByNurse;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getNoteType() { return noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public String getDataText() { return dataText; }
    public void setDataText(String dataText) { this.dataText = dataText; }

    public String getActionText() { return actionText; }
    public void setActionText(String actionText) { this.actionText = actionText; }

    public String getResponseText() { return responseText; }
    public void setResponseText(String responseText) { this.responseText = responseText; }

    public Integer getMorseFallScore() { return morseFallScore; }
    public void setMorseFallScore(Integer morseFallScore) { this.morseFallScore = morseFallScore; }

    public Integer getBradenScore() { return bradenScore; }
    public void setBradenScore(Integer bradenScore) { this.bradenScore = bradenScore; }

    public String getRecordedByNurse() { return recordedByNurse; }
    public void setRecordedByNurse(String recordedByNurse) { this.recordedByNurse = recordedByNurse; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
