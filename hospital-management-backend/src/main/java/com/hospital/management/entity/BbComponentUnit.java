package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_inventory_units",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_unit_bag", columnNames = "componentBagNumber")
    },
    indexes = {
        @Index(name = "idx_bb_unit_collection", columnList = "collection_id"),
        @Index(name = "idx_bb_unit_group_comp", columnList = "bloodGroup, componentType"),
        @Index(name = "idx_bb_unit_status", columnList = "stockStatus"),
        @Index(name = "idx_bb_unit_expiry", columnList = "expiryDateTime")
    }
)
public class BbComponentUnit extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 48)
    private String componentBagNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id", foreignKey = @ForeignKey(name = "fk_bb_unit_collection"))
    private BbBloodCollection collection;

    @Column(length = 48)
    private String parentBagNumber;

    @Column(nullable = false, length = 8)
    private String bloodGroup;

    @Column(nullable = false, length = 24)
    private String componentType;

    private Integer volumeMl = 250;

    private LocalDateTime collectionDateTime;
    private LocalDateTime preparationDateTime;

    @Column(nullable = false)
    private LocalDateTime expiryDateTime;

    @Column(length = 80)
    private String storageCentre = "Main Hospital Blood Centre";

    @Column(length = 80)
    private String storageEquipment = "Blood Fridge 1";

    @Column(length = 40)
    private String shelfPosition;

    @Column(length = 80)
    private String preparedBy;

    @Column(length = 80)
    private String verifiedBy;

    @Column(nullable = false, length = 24)
    private String stockStatus = "QUARANTINE";

    @Column(length = 32)
    private String reservedRequestCode;

    @Column(length = 300)
    private String discardReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getComponentBagNumber() { return componentBagNumber; }
    public void setComponentBagNumber(String componentBagNumber) { this.componentBagNumber = componentBagNumber; }

    public BbBloodCollection getCollection() { return collection; }
    public void setCollection(BbBloodCollection collection) { this.collection = collection; }

    public String getParentBagNumber() { return parentBagNumber; }
    public void setParentBagNumber(String parentBagNumber) { this.parentBagNumber = parentBagNumber; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getComponentType() { return componentType; }
    public void setComponentType(String componentType) { this.componentType = componentType; }

    public Integer getVolumeMl() { return volumeMl; }
    public void setVolumeMl(Integer volumeMl) { this.volumeMl = volumeMl; }

    public LocalDateTime getCollectionDateTime() { return collectionDateTime; }
    public void setCollectionDateTime(LocalDateTime collectionDateTime) { this.collectionDateTime = collectionDateTime; }

    public LocalDateTime getPreparationDateTime() { return preparationDateTime; }
    public void setPreparationDateTime(LocalDateTime preparationDateTime) { this.preparationDateTime = preparationDateTime; }

    public LocalDateTime getExpiryDateTime() { return expiryDateTime; }
    public void setExpiryDateTime(LocalDateTime expiryDateTime) { this.expiryDateTime = expiryDateTime; }

    public String getStorageCentre() { return storageCentre; }
    public void setStorageCentre(String storageCentre) { this.storageCentre = storageCentre; }

    public String getStorageEquipment() { return storageEquipment; }
    public void setStorageEquipment(String storageEquipment) { this.storageEquipment = storageEquipment; }

    public String getShelfPosition() { return shelfPosition; }
    public void setShelfPosition(String shelfPosition) { this.shelfPosition = shelfPosition; }

    public String getPreparedBy() { return preparedBy; }
    public void setPreparedBy(String preparedBy) { this.preparedBy = preparedBy; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public String getStockStatus() { return stockStatus; }
    public void setStockStatus(String stockStatus) { this.stockStatus = stockStatus; }

    public String getReservedRequestCode() { return reservedRequestCode; }
    public void setReservedRequestCode(String reservedRequestCode) { this.reservedRequestCode = reservedRequestCode; }

    public String getDiscardReason() { return discardReason; }
    public void setDiscardReason(String discardReason) { this.discardReason = discardReason; }
}
