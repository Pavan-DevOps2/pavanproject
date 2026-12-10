package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_diet_meal_logs",
    indexes = {
        @Index(name = "idx_ip_meal_order", columnList = "diet_order_id"),
        @Index(name = "idx_ip_meal_date_slot", columnList = "mealDate, mealSlot")
    }
)
public class IpDietMealLog extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diet_order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ip_meal_diet_order"))
    private IpDietOrder dietOrder;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false)
    private LocalDate mealDate;

    @Column(nullable = false, length = 24)
    private String mealSlot = "BREAKFAST";

    @Column(nullable = false, length = 24)
    private String deliveryStatus = "ORDERED";

    private LocalDateTime servedAt;

    @Column(length = 80)
    private String servedBy;

    @Column(length = 400)
    private String notes;

    @Column(length = 16)
    private String intakePercent;

    @Column(length = 400)
    private String toleranceNotes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpDietOrder getDietOrder() { return dietOrder; }
    public void setDietOrder(IpDietOrder dietOrder) { this.dietOrder = dietOrder; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }

    public String getMealSlot() { return mealSlot; }
    public void setMealSlot(String mealSlot) { this.mealSlot = mealSlot; }

    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }

    public LocalDateTime getServedAt() { return servedAt; }
    public void setServedAt(LocalDateTime servedAt) { this.servedAt = servedAt; }

    public String getServedBy() { return servedBy; }
    public void setServedBy(String servedBy) { this.servedBy = servedBy; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getIntakePercent() { return intakePercent; }
    public void setIntakePercent(String intakePercent) { this.intakePercent = intakePercent; }

    public String getToleranceNotes() { return toleranceNotes; }
    public void setToleranceNotes(String toleranceNotes) { this.toleranceNotes = toleranceNotes; }
}
