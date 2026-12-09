package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "diagnostic_auto_schedule_items")
public class DiagnosticAutoScheduleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false, foreignKey = @ForeignKey(name = "fk_diag_sched_item_sched"))
    private DiagnosticAutoSchedule schedule;

    @Column(nullable = false)
    private Long itemId;

    @Column(nullable = false, length = 180)
    private String itemName;

    @Column(nullable = false)
    private int maleTarget = 0;

    @Column(nullable = false)
    private int femaleTarget = 0;

    public int totalTarget() {
        return maleTarget + femaleTarget;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DiagnosticAutoSchedule getSchedule() { return schedule; }
    public void setSchedule(DiagnosticAutoSchedule schedule) { this.schedule = schedule; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public int getMaleTarget() { return maleTarget; }
    public void setMaleTarget(int maleTarget) { this.maleTarget = maleTarget; }

    public int getFemaleTarget() { return femaleTarget; }
    public void setFemaleTarget(int femaleTarget) { this.femaleTarget = femaleTarget; }
}
