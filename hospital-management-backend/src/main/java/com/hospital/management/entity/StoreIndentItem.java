package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "store_indent_items",
    indexes = {
        @Index(name = "idx_store_indi_ind", columnList = "indent_id")
    }
)
public class StoreIndentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "indent_id", nullable = false, foreignKey = @ForeignKey(name = "fk_store_indi_ind"))
    private StoreIndent indent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", foreignKey = @ForeignKey(name = "fk_store_indi_item"))
    private StoreItem item;

    @Column(nullable = false)
    private boolean customItem = false;

    @Column(length = 180)
    private String customItemName;

    @Column(length = 180)
    private String customSpec;

    @Column(length = 24)
    private String customUom;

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

    public StoreIndent getIndent() { return indent; }
    public void setIndent(StoreIndent indent) { this.indent = indent; }

    public StoreItem getItem() { return item; }
    public void setItem(StoreItem item) { this.item = item; }

    public boolean isCustomItem() { return customItem; }
    public void setCustomItem(boolean customItem) { this.customItem = customItem; }

    public String getCustomItemName() { return customItemName; }
    public void setCustomItemName(String customItemName) { this.customItemName = customItemName; }

    public String getCustomSpec() { return customSpec; }
    public void setCustomSpec(String customSpec) { this.customSpec = customSpec; }

    public String getCustomUom() { return customUom; }
    public void setCustomUom(String customUom) { this.customUom = customUom; }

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
