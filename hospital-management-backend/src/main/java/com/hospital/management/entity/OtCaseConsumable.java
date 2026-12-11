package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "ot_case_consumable",
    indexes = {
        @Index(name = "idx_ot_cons_case", columnList = "surgery_case_id")
    }
)
public class OtCaseConsumable extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_cons_case"))
    private OtSurgeryCase surgeryCase;

    @Column(nullable = false, length = 24)
    private String itemType = "CONSUMABLE"; // MEDICINE | CONSUMABLE | IMPLANT | EQUIPMENT

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicine_id", foreignKey = @ForeignKey(name = "fk_ot_cons_medicine"))
    private MedicineMaster medicine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", foreignKey = @ForeignKey(name = "fk_ot_cons_batch"))
    private MedicineStockBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", foreignKey = @ForeignKey(name = "fk_ot_cons_equip"))
    private OtEquipmentMaster equipment;

    @Column(length = 40)
    private String itemCode;

    @Column(nullable = false, length = 180)
    private String itemName;

    @Column(length = 80)
    private String lotSerialNo;

    @Column(length = 80)
    private String udiCode;

    @Column(length = 120)
    private String manufacturer;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    private Long billedChargeId;

    @Column(length = 400)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public MedicineMaster getMedicine() { return medicine; }
    public void setMedicine(MedicineMaster medicine) { this.medicine = medicine; }

    public MedicineStockBatch getBatch() { return batch; }
    public void setBatch(MedicineStockBatch batch) { this.batch = batch; }

    public OtEquipmentMaster getEquipment() { return equipment; }
    public void setEquipment(OtEquipmentMaster equipment) { this.equipment = equipment; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getLotSerialNo() { return lotSerialNo; }
    public void setLotSerialNo(String lotSerialNo) { this.lotSerialNo = lotSerialNo; }

    public String getUdiCode() { return udiCode; }
    public void setUdiCode(String udiCode) { this.udiCode = udiCode; }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public Long getBilledChargeId() { return billedChargeId; }
    public void setBilledChargeId(Long billedChargeId) { this.billedChargeId = billedChargeId; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
