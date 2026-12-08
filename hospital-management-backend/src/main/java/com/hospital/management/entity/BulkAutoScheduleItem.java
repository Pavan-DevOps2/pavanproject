package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "bulk_auto_schedule_items")
public class BulkAutoScheduleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private BulkAutoSchedule schedule;

    @Column(nullable = false, length = 120)
    private String specialization;

    @Column(nullable = false)
    private int newMaleTarget = 0;

    @Column(nullable = false)
    private int newFemaleTarget = 0;

    @Column(nullable = false)
    private int oldMaleTarget = 0;

    @Column(nullable = false)
    private int oldFemaleTarget = 0;

    public int totalTarget() {
        return newMaleTarget + newFemaleTarget + oldMaleTarget + oldFemaleTarget;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BulkAutoSchedule getSchedule() { return schedule; }
    public void setSchedule(BulkAutoSchedule schedule) { this.schedule = schedule; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public int getNewMaleTarget() { return newMaleTarget; }
    public void setNewMaleTarget(int newMaleTarget) { this.newMaleTarget = newMaleTarget; }

    public int getNewFemaleTarget() { return newFemaleTarget; }
    public void setNewFemaleTarget(int newFemaleTarget) { this.newFemaleTarget = newFemaleTarget; }

    public int getOldMaleTarget() { return oldMaleTarget; }
    public void setOldMaleTarget(int oldMaleTarget) { this.oldMaleTarget = oldMaleTarget; }

    public int getOldFemaleTarget() { return oldFemaleTarget; }
    public void setOldFemaleTarget(int oldFemaleTarget) { this.oldFemaleTarget = oldFemaleTarget; }
}
