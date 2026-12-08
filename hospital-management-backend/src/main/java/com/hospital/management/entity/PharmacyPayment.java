package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "pharmacy_payment",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_phm_pay_receipt", columnNames = "receiptNo")
    },
    indexes = {
        @Index(name = "idx_phm_pay_sale", columnList = "sale_id"),
        @Index(name = "idx_phm_pay_ipid", columnList = "ipid")
    }
)
public class PharmacyPayment extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String receiptNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false, foreignKey = @ForeignKey(name = "fk_phm_pay_sale"))
    private PharmacySale sale;

    @Column(length = 32)
    private String ipid;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String paymentMode = "CASH"; // CASH | UPI | CARD | BANK | ADVANCE_ADJ

    @Column(length = 300)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime paidAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReceiptNo() { return receiptNo; }
    public void setReceiptNo(String receiptNo) { this.receiptNo = receiptNo; }

    public PharmacySale getSale() { return sale; }
    public void setSale(PharmacySale sale) { this.sale = sale; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
