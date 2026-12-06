package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "nursing_handover_items",
    indexes = {
        @Index(name = "idx_nhi_handover", columnList = "handover_id"),
        @Index(name = "idx_nhi_ipid", columnList = "ipid")
    }
)
public class NursingHandoverItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "handover_id", nullable = false, foreignKey = @ForeignKey(name = "fk_nhi_handover"))
    private NursingShiftHandover handover;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_nhi_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(length = 32)
    private String bedNumber;

    @Column(length = 160)
    private String patientName;

    @Column(length = 120)
    private String doctor;

    @Column(length = 300)
    private String latestVitalsSummary;

    @Column(length = 200)
    private String activeDietSummary;

    private int pendingTasksCount = 0;
    private int dueMedsCount = 0;

    @Column(length = 600)
    private String situation;

    @Column(length = 600)
    private String background;

    @Column(length = 600)
    private String assessment;

    @Column(length = 600)
    private String recommendation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public NursingShiftHandover getHandover() { return handover; }
    public void setHandover(NursingShiftHandover handover) { this.handover = handover; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }

    public String getLatestVitalsSummary() { return latestVitalsSummary; }
    public void setLatestVitalsSummary(String latestVitalsSummary) { this.latestVitalsSummary = latestVitalsSummary; }

    public String getActiveDietSummary() { return activeDietSummary; }
    public void setActiveDietSummary(String activeDietSummary) { this.activeDietSummary = activeDietSummary; }

    public int getPendingTasksCount() { return pendingTasksCount; }
    public void setPendingTasksCount(int pendingTasksCount) { this.pendingTasksCount = pendingTasksCount; }

    public int getDueMedsCount() { return dueMedsCount; }
    public void setDueMedsCount(int dueMedsCount) { this.dueMedsCount = dueMedsCount; }

    public String getSituation() { return situation; }
    public void setSituation(String situation) { this.situation = situation; }

    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }

    public String getAssessment() { return assessment; }
    public void setAssessment(String assessment) { this.assessment = assessment; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }
}
