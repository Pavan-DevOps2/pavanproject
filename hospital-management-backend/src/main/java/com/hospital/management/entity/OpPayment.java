package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "op_payment",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_op_payment_receipt", columnNames = "receiptNo")
    },
    indexes = {
        @Index(name = "idx_op_payment_bill", columnList = "op_bill_id")
    }
)
public class OpPayment extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String receiptNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "op_bill_id", nullable = false, foreignKey = @ForeignKey(name = "fk_op_payment_bill"))
    private OpBill opBill;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String paymentMode = "CASH";

    @Column(length = 80)
    private String referenceNo;

    @Column(length = 300)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReceiptNo() { return receiptNo; }
    public void setReceiptNo(String receiptNo) { this.receiptNo = receiptNo; }

    public OpBill getOpBill() { return opBill; }
    public void setOpBill(OpBill opBill) { this.opBill = opBill; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String referenceNo) { this.referenceNo = referenceNo; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
