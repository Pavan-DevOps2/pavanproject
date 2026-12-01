package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ip_bed_transfers")
public class IpBedTransfer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admission_id", nullable = false)
    private IpAdmission admission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @Column(nullable = false)
    private String fromBedType;

    @Column(nullable = false)
    private String fromWardName;

    @Column(nullable = false)
    private String fromBedNumber;

    @Column(nullable = false)
    private String requestedBedType;

    @Column(nullable = false)
    private String allottedBedType;

    @Column(nullable = false)
    private String tariffToBill;

    @Column(nullable = false)
    private String toWardName;

    @Column(nullable = false)
    private String toBedNumber;

    @Column(nullable = false)
    private LocalDateTime transferredAt;

    @PrePersist
    void beforeInsert() {
        if (transferredAt == null) transferredAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpAdmission getAdmission() { return admission; }
    public void setAdmission(IpAdmission admission) { this.admission = admission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getFromBedType() { return fromBedType; }
    public void setFromBedType(String fromBedType) { this.fromBedType = fromBedType; }

    public String getFromWardName() { return fromWardName; }
    public void setFromWardName(String fromWardName) { this.fromWardName = fromWardName; }

    public String getFromBedNumber() { return fromBedNumber; }
    public void setFromBedNumber(String fromBedNumber) { this.fromBedNumber = fromBedNumber; }

    public String getRequestedBedType() { return requestedBedType; }
    public void setRequestedBedType(String requestedBedType) { this.requestedBedType = requestedBedType; }

    public String getAllottedBedType() { return allottedBedType; }
    public void setAllottedBedType(String allottedBedType) { this.allottedBedType = allottedBedType; }

    public String getTariffToBill() { return tariffToBill; }
    public void setTariffToBill(String tariffToBill) { this.tariffToBill = tariffToBill; }

    public String getToWardName() { return toWardName; }
    public void setToWardName(String toWardName) { this.toWardName = toWardName; }

    public String getToBedNumber() { return toBedNumber; }
    public void setToBedNumber(String toBedNumber) { this.toBedNumber = toBedNumber; }

    public LocalDateTime getTransferredAt() { return transferredAt; }
    public void setTransferredAt(LocalDateTime transferredAt) { this.transferredAt = transferredAt; }
}
