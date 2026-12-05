package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
    name = "nursing_care_plans",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ncp_code", columnNames = "planCode")
    },
    indexes = {
        @Index(name = "idx_ncp_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_ncp_ipid", columnList = "ipid"),
        @Index(name = "idx_ncp_status", columnList = "status")
    }
)
public class NursingCarePlan extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String planCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ncp_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(nullable = false, length = 500)
    private String nursingDiagnosis;

    @Column(length = 1000)
    private String expectedGoal;

    @Column(length = 2000)
    private String interventions;

    @Column(nullable = false, length = 20)
    private String priority = "ROUTINE";

    private LocalDate targetDate;

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE";

    @Column(length = 80)
    private String createdByNurse;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getNursingDiagnosis() { return nursingDiagnosis; }
    public void setNursingDiagnosis(String nursingDiagnosis) { this.nursingDiagnosis = nursingDiagnosis; }

    public String getExpectedGoal() { return expectedGoal; }
    public void setExpectedGoal(String expectedGoal) { this.expectedGoal = expectedGoal; }

    public String getInterventions() { return interventions; }
    public void setInterventions(String interventions) { this.interventions = interventions; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedByNurse() { return createdByNurse; }
    public void setCreatedByNurse(String createdByNurse) { this.createdByNurse = createdByNurse; }
}
