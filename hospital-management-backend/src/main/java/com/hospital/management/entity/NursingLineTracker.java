package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "nursing_line_trackers",
    indexes = {
        @Index(name = "idx_nlt_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_nlt_ipid", columnList = "ipid"),
        @Index(name = "idx_nlt_status", columnList = "status")
    }
)
public class NursingLineTracker extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_nlt_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String lineType = "IV_CANNULA";

    @Column(length = 120)
    private String site;

    @Column(length = 40)
    private String gaugeOrSize;

    @Column(nullable = false)
    private LocalDateTime insertedAt;

    private LocalDateTime dueReplacementAt;

    private LocalDateTime removedAt;

    @Column(length = 80)
    private String insertedBy;

    @Column(length = 80)
    private String removedBy;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getLineType() { return lineType; }
    public void setLineType(String lineType) { this.lineType = lineType; }

    public String getSite() { return site; }
    public void setSite(String site) { this.site = site; }

    public String getGaugeOrSize() { return gaugeOrSize; }
    public void setGaugeOrSize(String gaugeOrSize) { this.gaugeOrSize = gaugeOrSize; }

    public LocalDateTime getInsertedAt() { return insertedAt; }
    public void setInsertedAt(LocalDateTime insertedAt) { this.insertedAt = insertedAt; }

    public LocalDateTime getDueReplacementAt() { return dueReplacementAt; }
    public void setDueReplacementAt(LocalDateTime dueReplacementAt) { this.dueReplacementAt = dueReplacementAt; }

    public LocalDateTime getRemovedAt() { return removedAt; }
    public void setRemovedAt(LocalDateTime removedAt) { this.removedAt = removedAt; }

    public String getInsertedBy() { return insertedBy; }
    public void setInsertedBy(String insertedBy) { this.insertedBy = insertedBy; }

    public String getRemovedBy() { return removedBy; }
    public void setRemovedBy(String removedBy) { this.removedBy = removedBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
