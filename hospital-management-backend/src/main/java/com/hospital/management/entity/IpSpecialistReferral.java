package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_specialist_referrals",
    indexes = {
        @Index(name = "idx_isr_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_isr_ipid", columnList = "ipid"),
        @Index(name = "idx_isr_status", columnList = "status")
    }
)
public class IpSpecialistReferral extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String referralCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_isr_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 120)
    private String requestingDoctor;

    @Column(nullable = false, length = 120)
    private String targetSpecialty;

    @Column(length = 120)
    private String targetDoctor;

    @Column(nullable = false, length = 20)
    private String urgency = "ROUTINE";

    @Column(nullable = false, length = 1500)
    private String reason;

    @Column(length = 2000)
    private String consultantReply;

    @Column(nullable = false, length = 24)
    private String status = "REQUESTED";

    @Column(length = 80)
    private String repliedBy;

    private LocalDateTime repliedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReferralCode() { return referralCode; }
    public void setReferralCode(String referralCode) { this.referralCode = referralCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getRequestingDoctor() { return requestingDoctor; }
    public void setRequestingDoctor(String requestingDoctor) { this.requestingDoctor = requestingDoctor; }

    public String getTargetSpecialty() { return targetSpecialty; }
    public void setTargetSpecialty(String targetSpecialty) { this.targetSpecialty = targetSpecialty; }

    public String getTargetDoctor() { return targetDoctor; }
    public void setTargetDoctor(String targetDoctor) { this.targetDoctor = targetDoctor; }

    public String getUrgency() { return urgency; }
    public void setUrgency(String urgency) { this.urgency = urgency; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getConsultantReply() { return consultantReply; }
    public void setConsultantReply(String consultantReply) { this.consultantReply = consultantReply; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRepliedBy() { return repliedBy; }
    public void setRepliedBy(String repliedBy) { this.repliedBy = repliedBy; }

    public LocalDateTime getRepliedAt() { return repliedAt; }
    public void setRepliedAt(LocalDateTime repliedAt) { this.repliedAt = repliedAt; }
}
