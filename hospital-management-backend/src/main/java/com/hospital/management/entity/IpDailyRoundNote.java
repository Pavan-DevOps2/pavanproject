package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_daily_round_notes",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_round_code", columnNames = "roundCode")
    },
    indexes = {
        @Index(name = "idx_ip_round_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_ip_round_ipid", columnList = "ipid"),
        @Index(name = "idx_ip_round_dt", columnList = "roundDateTime")
    }
)
public class IpDailyRoundNote extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String roundCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_round_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(nullable = false)
    private LocalDateTime roundDateTime;

    @Column(nullable = false, length = 24)
    private String roundType = "MORNING";

    @Column(nullable = false, length = 120)
    private String doctorName;

    @Column(nullable = false, length = 20)
    private String severityFlag = "STABLE";

    @Column(length = 1500)
    private String subjectiveFindings;

    @Column(length = 1500)
    private String objectiveFindings;

    @Column(length = 1500)
    private String assessment;

    @Column(length = 2000)
    private String planAndAdvice;

    @Column(length = 2000)
    private String medications;

    @Column(nullable = false)
    private boolean nurseAcknowledged = false;

    @Column(length = 80)
    private String acknowledgedByNurse;

    private LocalDateTime acknowledgedAt;

    @Column(length = 600)
    private String acknowledgementNotes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoundCode() { return roundCode; }
    public void setRoundCode(String roundCode) { this.roundCode = roundCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public LocalDateTime getRoundDateTime() { return roundDateTime; }
    public void setRoundDateTime(LocalDateTime roundDateTime) { this.roundDateTime = roundDateTime; }

    public String getRoundType() { return roundType; }
    public void setRoundType(String roundType) { this.roundType = roundType; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public String getSeverityFlag() { return severityFlag; }
    public void setSeverityFlag(String severityFlag) { this.severityFlag = severityFlag; }

    public String getSubjectiveFindings() { return subjectiveFindings; }
    public void setSubjectiveFindings(String subjectiveFindings) { this.subjectiveFindings = subjectiveFindings; }

    public String getObjectiveFindings() { return objectiveFindings; }
    public void setObjectiveFindings(String objectiveFindings) { this.objectiveFindings = objectiveFindings; }

    public String getAssessment() { return assessment; }
    public void setAssessment(String assessment) { this.assessment = assessment; }

    public String getPlanAndAdvice() { return planAndAdvice; }
    public void setPlanAndAdvice(String planAndAdvice) { this.planAndAdvice = planAndAdvice; }

    public String getMedications() { return medications; }
    public void setMedications(String medications) { this.medications = medications; }

    public boolean isNurseAcknowledged() { return nurseAcknowledged; }
    public void setNurseAcknowledged(boolean nurseAcknowledged) { this.nurseAcknowledged = nurseAcknowledged; }

    public String getAcknowledgedByNurse() { return acknowledgedByNurse; }
    public void setAcknowledgedByNurse(String acknowledgedByNurse) { this.acknowledgedByNurse = acknowledgedByNurse; }

    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }

    public String getAcknowledgementNotes() { return acknowledgementNotes; }
    public void setAcknowledgementNotes(String acknowledgementNotes) { this.acknowledgementNotes = acknowledgementNotes; }
}
