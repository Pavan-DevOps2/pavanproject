package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_service_orders",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_srv_order_code", columnNames = "orderCode")
    },
    indexes = {
        @Index(name = "idx_ip_srv_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_ip_srv_ipid", columnList = "ipid"),
        @Index(name = "idx_ip_srv_status", columnList = "status")
    }
)
public class IpServiceOrder extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_srv_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", foreignKey = @ForeignKey(name = "fk_ip_srv_master"))
    private ServiceMaster service;

    @Column(length = 32)
    private String serviceCode;

    @Column(nullable = false, length = 180)
    private String serviceName;

    @Column(length = 80)
    private String categoryName;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal estimatedRate = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String priority = "ROUTINE";

    @Column(length = 120)
    private String orderedBy;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    @Column(nullable = false, length = 24)
    private String status = "ORDERED";

    private LocalDateTime completedAt;

    @Column(length = 80)
    private String completedBy;

    @Column(nullable = false)
    private boolean postToBilling = true;

    private Long billedChargeId;

    @Column(length = 800)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public ServiceMaster getService() { return service; }
    public void setService(ServiceMaster service) { this.service = service; }

    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String serviceCode) { this.serviceCode = serviceCode; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getEstimatedRate() { return estimatedRate; }
    public void setEstimatedRate(BigDecimal estimatedRate) { this.estimatedRate = estimatedRate; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getOrderedBy() { return orderedBy; }
    public void setOrderedBy(String orderedBy) { this.orderedBy = orderedBy; }

    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getCompletedBy() { return completedBy; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }

    public boolean isPostToBilling() { return postToBilling; }
    public void setPostToBilling(boolean postToBilling) { this.postToBilling = postToBilling; }

    public Long getBilledChargeId() { return billedChargeId; }
    public void setBilledChargeId(Long billedChargeId) { this.billedChargeId = billedChargeId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
