package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "ip_final_bill",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ip_final_bill_no", columnNames = "billNo")
    },
    indexes = {
        @Index(name = "idx_ip_bill_admission", columnList = "ip_admission_id"),
        @Index(name = "idx_ip_bill_ipid", columnList = "ipid"),
        @Index(name = "idx_ip_bill_date", columnList = "billDate")
    }
)
public class IpFinalBill extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String billNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_bill_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_bill_patient"))
    private Patient patient;

    @Column(nullable = false)
    private LocalDate billDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal charityAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal netAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal sponsorAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal advanceAdjusted = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal balancePaid = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal dueAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String status = "FINALIZED";

    @Column(length = 24)
    private String paymentMode;

    @Column(length = 24)
    private String feeType;

    @Column(length = 400)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBillNo() { return billNo; }
    public void setBillNo(String billNo) { this.billNo = billNo; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public LocalDate getBillDate() { return billDate; }
    public void setBillDate(LocalDate billDate) { this.billDate = billDate; }

    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public BigDecimal getCharityAmount() { return charityAmount; }
    public void setCharityAmount(BigDecimal charityAmount) { this.charityAmount = charityAmount; }

    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }

    public BigDecimal getSponsorAmount() { return sponsorAmount; }
    public void setSponsorAmount(BigDecimal sponsorAmount) { this.sponsorAmount = sponsorAmount; }

    public BigDecimal getAdvanceAdjusted() { return advanceAdjusted; }
    public void setAdvanceAdjusted(BigDecimal advanceAdjusted) { this.advanceAdjusted = advanceAdjusted; }

    public BigDecimal getBalancePaid() { return balancePaid; }
    public void setBalancePaid(BigDecimal balancePaid) { this.balancePaid = balancePaid; }

    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }

    public BigDecimal getDueAmount() { return dueAmount; }
    public void setDueAmount(BigDecimal dueAmount) { this.dueAmount = dueAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getFeeType() { return feeType; }
    public void setFeeType(String feeType) { this.feeType = feeType; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
