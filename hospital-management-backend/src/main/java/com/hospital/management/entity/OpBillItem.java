package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "op_bill_item",
    indexes = {
        @Index(name = "idx_op_bill_item_bill", columnList = "op_bill_id")
    }
)
public class OpBillItem extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "op_bill_id", nullable = false, foreignKey = @ForeignKey(name = "fk_op_bill_item_bill"))
    private OpBill opBill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", foreignKey = @ForeignKey(name = "fk_op_bill_item_service"))
    private ServiceMaster service;

    @Column(length = 32)
    private String itemCode;

    @Column(nullable = false, length = 160)
    private String itemName;

    @Column(length = 80)
    private String categoryName;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal netAmount = BigDecimal.ZERO;

    private Long labTestId;
    private Long labOrderId;
    private Long radiologyOrderId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OpBill getOpBill() { return opBill; }
    public void setOpBill(OpBill opBill) { this.opBill = opBill; }

    public ServiceMaster getService() { return service; }
    public void setService(ServiceMaster service) { this.service = service; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }

    public Long getLabTestId() { return labTestId; }
    public void setLabTestId(Long labTestId) { this.labTestId = labTestId; }

    public Long getLabOrderId() { return labOrderId; }
    public void setLabOrderId(Long labOrderId) { this.labOrderId = labOrderId; }

    public Long getRadiologyOrderId() { return radiologyOrderId; }
    public void setRadiologyOrderId(Long radiologyOrderId) { this.radiologyOrderId = radiologyOrderId; }
}
