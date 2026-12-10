package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_diet_orders",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_diet_code", columnNames = "dietCode")
    },
    indexes = {
        @Index(name = "idx_ip_diet_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_ip_diet_ipid", columnList = "ipid"),
        @Index(name = "idx_ip_diet_status", columnList = "status")
    }
)
public class IpDietOrder extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String dietCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_diet_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(nullable = false, length = 40)
    private String dietType = "NORMAL";

    @Column(nullable = false)
    private boolean npo = false;

    @Column(length = 500)
    private String allergiesAndRestrictions;

    private Integer caloriesTarget;

    @Column(length = 120)
    private String orderedBy;

    @Column(nullable = false)
    private LocalDateTime startDateTime;

    private LocalDateTime endDateTime;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(length = 1000)
    private String instructions;

    @Column(nullable = false)
    private boolean nurseAcknowledged = false;

    @Column(length = 80)
    private String acknowledgedByNurse;

    private LocalDateTime acknowledgedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDietCode() { return dietCode; }
    public void setDietCode(String dietCode) { this.dietCode = dietCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getDietType() { return dietType; }
    public void setDietType(String dietType) { this.dietType = dietType; }

    public boolean isNpo() { return npo; }
    public void setNpo(boolean npo) { this.npo = npo; }

    public String getAllergiesAndRestrictions() { return allergiesAndRestrictions; }
    public void setAllergiesAndRestrictions(String allergiesAndRestrictions) { this.allergiesAndRestrictions = allergiesAndRestrictions; }

    public Integer getCaloriesTarget() { return caloriesTarget; }
    public void setCaloriesTarget(Integer caloriesTarget) { this.caloriesTarget = caloriesTarget; }

    public String getOrderedBy() { return orderedBy; }
    public void setOrderedBy(String orderedBy) { this.orderedBy = orderedBy; }

    public LocalDateTime getStartDateTime() { return startDateTime; }
    public void setStartDateTime(LocalDateTime startDateTime) { this.startDateTime = startDateTime; }

    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) { this.endDateTime = endDateTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public boolean isNurseAcknowledged() { return nurseAcknowledged; }
    public void setNurseAcknowledged(boolean nurseAcknowledged) { this.nurseAcknowledged = nurseAcknowledged; }

    public String getAcknowledgedByNurse() { return acknowledgedByNurse; }
    public void setAcknowledgedByNurse(String acknowledgedByNurse) { this.acknowledgedByNurse = acknowledgedByNurse; }

    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
}
