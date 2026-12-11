package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "pharmacy_indent_items",
    indexes = {
        @Index(name = "idx_pharm_indi_ind", columnList = "indent_id")
    }
)
public class PharmacyIndentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "indent_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_indi_ind"))
    private PharmacyIndent indent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pharm_indi_med"))
    private MedicineMaster medicine;

    @Column(nullable = false)
    private Integer requestedQty;

    @Column(nullable = false)
    private Integer approvedQty = 0;

    @Column(nullable = false)
    private Integer issuedQty = 0;

    @Column(nullable = false)
    private Integer receivedQty = 0;

    @Column(length = 240)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PharmacyIndent getIndent() { return indent; }
    public void setIndent(PharmacyIndent indent) { this.indent = indent; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public Integer getRequestedQty() { return requestedQty; }
    public void setRequestedQty(Integer requestedQty) { this.requestedQty = requestedQty; }

    public Integer getApprovedQty() { return approvedQty; }
    public void setApprovedQty(Integer approvedQty) { this.approvedQty = approvedQty; }

    public Integer getIssuedQty() { return issuedQty; }
    public void setIssuedQty(Integer issuedQty) { this.issuedQty = issuedQty; }

    public Integer getReceivedQty() { return receivedQty; }
    public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
