package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "nursing_vitals_records",
    indexes = {
        @Index(name = "idx_nv_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_nv_ipid_dt", columnList = "ipid, recordedAt"),
        @Index(name = "idx_nv_alert", columnList = "alertFlag")
    }
)
public class NursingVitalsRecord extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_nv_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    @Column(nullable = false, length = 20)
    private String shift = "MORNING";

    @Column(precision = 5, scale = 1)
    private BigDecimal tempF;

    private Integer pulseBpm;
    private Integer bpSystolic;
    private Integer bpDiastolic;
    private Integer respRate;
    private Integer spo2Pct;
    private Integer bloodSugarMgDl;
    private Integer painScore;
    private Integer gcsScore;
    private Integer intakeMl;
    private Integer outputMl;

    @Column(nullable = false, length = 20)
    private String alertFlag = "NORMAL";

    private Integer mewsScore;

    @Column(length = 80)
    private String recordedByNurse;

    @Column(length = 600)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }

    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }

    public BigDecimal getTempF() { return tempF; }
    public void setTempF(BigDecimal tempF) { this.tempF = tempF; }

    public Integer getPulseBpm() { return pulseBpm; }
    public void setPulseBpm(Integer pulseBpm) { this.pulseBpm = pulseBpm; }

    public Integer getBpSystolic() { return bpSystolic; }
    public void setBpSystolic(Integer bpSystolic) { this.bpSystolic = bpSystolic; }

    public Integer getBpDiastolic() { return bpDiastolic; }
    public void setBpDiastolic(Integer bpDiastolic) { this.bpDiastolic = bpDiastolic; }

    public Integer getRespRate() { return respRate; }
    public void setRespRate(Integer respRate) { this.respRate = respRate; }

    public Integer getSpo2Pct() { return spo2Pct; }
    public void setSpo2Pct(Integer spo2Pct) { this.spo2Pct = spo2Pct; }

    public Integer getBloodSugarMgDl() { return bloodSugarMgDl; }
    public void setBloodSugarMgDl(Integer bloodSugarMgDl) { this.bloodSugarMgDl = bloodSugarMgDl; }

    public Integer getPainScore() { return painScore; }
    public void setPainScore(Integer painScore) { this.painScore = painScore; }

    public Integer getGcsScore() { return gcsScore; }
    public void setGcsScore(Integer gcsScore) { this.gcsScore = gcsScore; }

    public Integer getIntakeMl() { return intakeMl; }
    public void setIntakeMl(Integer intakeMl) { this.intakeMl = intakeMl; }

    public Integer getOutputMl() { return outputMl; }
    public void setOutputMl(Integer outputMl) { this.outputMl = outputMl; }

    public String getAlertFlag() { return alertFlag; }
    public void setAlertFlag(String alertFlag) { this.alertFlag = alertFlag; }

    public Integer getMewsScore() { return mewsScore; }
    public void setMewsScore(Integer mewsScore) { this.mewsScore = mewsScore; }

    public String getRecordedByNurse() { return recordedByNurse; }
    public void setRecordedByNurse(String recordedByNurse) { this.recordedByNurse = recordedByNurse; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
