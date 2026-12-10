package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "nursing_care_tasks",
    indexes = {
        @Index(name = "idx_nct_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_nct_ipid", columnList = "ipid"),
        @Index(name = "idx_nct_status", columnList = "status"),
        @Index(name = "idx_nct_due", columnList = "dueAt")
    }
)
public class NursingCareTask extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "care_plan_id", foreignKey = @ForeignKey(name = "fk_nct_care_plan"))
    private NursingCarePlan carePlan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_nct_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String taskCategory = "GENERAL";

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String instructions;

    @Column(nullable = false, length = 20)
    private String priority = "ROUTINE";

    @Column(length = 20)
    private String frequency = "ONCE";

    @Column(nullable = false)
    private LocalDateTime dueAt;

    @Column(nullable = false, length = 24)
    private String status = "PENDING";

    @Column(length = 80)
    private String assignedNurse;

    @Column(length = 80)
    private String completedBy;

    private LocalDateTime completedAt;

    @Column(length = 600)
    private String completionNotes;

    private Long sourceRoundId;

    @Column(length = 120)
    private String orderedByDoctor;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public NursingCarePlan getCarePlan() { return carePlan; }
    public void setCarePlan(NursingCarePlan carePlan) { this.carePlan = carePlan; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getTaskCategory() { return taskCategory; }
    public void setTaskCategory(String taskCategory) { this.taskCategory = taskCategory; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public LocalDateTime getDueAt() { return dueAt; }
    public void setDueAt(LocalDateTime dueAt) { this.dueAt = dueAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAssignedNurse() { return assignedNurse; }
    public void setAssignedNurse(String assignedNurse) { this.assignedNurse = assignedNurse; }

    public String getCompletedBy() { return completedBy; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getCompletionNotes() { return completionNotes; }
    public void setCompletionNotes(String completionNotes) { this.completionNotes = completionNotes; }

    public Long getSourceRoundId() { return sourceRoundId; }
    public void setSourceRoundId(Long sourceRoundId) { this.sourceRoundId = sourceRoundId; }

    public String getOrderedByDoctor() { return orderedByDoctor; }
    public void setOrderedByDoctor(String orderedByDoctor) { this.orderedByDoctor = orderedByDoctor; }
}
