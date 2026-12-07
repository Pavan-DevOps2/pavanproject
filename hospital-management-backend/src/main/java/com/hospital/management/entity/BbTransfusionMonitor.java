package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_transfusion_monitoring",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_trn_code", columnNames = "transfusionCode")
    },
    indexes = {
        @Index(name = "idx_bb_trn_issue", columnList = "issue_id")
    }
)
public class BbTransfusionMonitor extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String transfusionCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issue_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_trn_issue"))
    private BbBloodIssue bloodIssue;

    private LocalDateTime transfusionStartTime;
    private LocalDateTime transfusionEndTime;

    @Column(length = 80)
    private String nurseName;

    @Column(length = 120)
    private String doctorName;

    @Column(precision = 4, scale = 1)
    private BigDecimal baselineTempC;
    private Integer baselinePulse;
    @Column(length = 24)
    private String baselineBp;
    private Integer baselineRespRate;
    private Integer baselineSpo2;

    @Column(precision = 4, scale = 1)
    private BigDecimal duringTempC;
    private Integer duringPulse;
    @Column(length = 24)
    private String duringBp;
    private Integer duringRespRate;
    private Integer duringSpo2;

    @Column(precision = 4, scale = 1)
    private BigDecimal endTempC;
    private Integer endPulse;
    @Column(length = 24)
    private String endBp;
    private Integer endRespRate;
    private Integer endSpo2;

    private boolean reactionOccurred = false;

    @Column(length = 24)
    private String reactionSeverity = "NONE";

    @Column(length = 500)
    private String reactionNotes;

    @Column(nullable = false, length = 24)
    private String status = "IN_PROGRESS";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransfusionCode() { return transfusionCode; }
    public void setTransfusionCode(String transfusionCode) { this.transfusionCode = transfusionCode; }

    public BbBloodIssue getBloodIssue() { return bloodIssue; }
    public void setBloodIssue(BbBloodIssue bloodIssue) { this.bloodIssue = bloodIssue; }

    public LocalDateTime getTransfusionStartTime() { return transfusionStartTime; }
    public void setTransfusionStartTime(LocalDateTime transfusionStartTime) { this.transfusionStartTime = transfusionStartTime; }

    public LocalDateTime getTransfusionEndTime() { return transfusionEndTime; }
    public void setTransfusionEndTime(LocalDateTime transfusionEndTime) { this.transfusionEndTime = transfusionEndTime; }

    public String getNurseName() { return nurseName; }
    public void setNurseName(String nurseName) { this.nurseName = nurseName; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public BigDecimal getBaselineTempC() { return baselineTempC; }
    public void setBaselineTempC(BigDecimal baselineTempC) { this.baselineTempC = baselineTempC; }

    public Integer getBaselinePulse() { return baselinePulse; }
    public void setBaselinePulse(Integer baselinePulse) { this.baselinePulse = baselinePulse; }

    public String getBaselineBp() { return baselineBp; }
    public void setBaselineBp(String baselineBp) { this.baselineBp = baselineBp; }

    public Integer getBaselineRespRate() { return baselineRespRate; }
    public void setBaselineRespRate(Integer baselineRespRate) { this.baselineRespRate = baselineRespRate; }

    public Integer getBaselineSpo2() { return baselineSpo2; }
    public void setBaselineSpo2(Integer baselineSpo2) { this.baselineSpo2 = baselineSpo2; }

    public BigDecimal getDuringTempC() { return duringTempC; }
    public void setDuringTempC(BigDecimal duringTempC) { this.duringTempC = duringTempC; }

    public Integer getDuringPulse() { return duringPulse; }
    public void setDuringPulse(Integer duringPulse) { this.duringPulse = duringPulse; }

    public String getDuringBp() { return duringBp; }
    public void setDuringBp(String duringBp) { this.duringBp = duringBp; }

    public Integer getDuringRespRate() { return duringRespRate; }
    public void setDuringRespRate(Integer duringRespRate) { this.duringRespRate = duringRespRate; }

    public Integer getDuringSpo2() { return duringSpo2; }
    public void setDuringSpo2(Integer duringSpo2) { this.duringSpo2 = duringSpo2; }

    public BigDecimal getEndTempC() { return endTempC; }
    public void setEndTempC(BigDecimal endTempC) { this.endTempC = endTempC; }

    public Integer getEndPulse() { return endPulse; }
    public void setEndPulse(Integer endPulse) { this.endPulse = endPulse; }

    public String getEndBp() { return endBp; }
    public void setEndBp(String endBp) { this.endBp = endBp; }

    public Integer getEndRespRate() { return endRespRate; }
    public void setEndRespRate(Integer endRespRate) { this.endRespRate = endRespRate; }

    public Integer getEndSpo2() { return endSpo2; }
    public void setEndSpo2(Integer endSpo2) { this.endSpo2 = endSpo2; }

    public boolean isReactionOccurred() { return reactionOccurred; }
    public void setReactionOccurred(boolean reactionOccurred) { this.reactionOccurred = reactionOccurred; }

    public String getReactionSeverity() { return reactionSeverity; }
    public void setReactionSeverity(String reactionSeverity) { this.reactionSeverity = reactionSeverity; }

    public String getReactionNotes() { return reactionNotes; }
    public void setReactionNotes(String reactionNotes) { this.reactionNotes = reactionNotes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
