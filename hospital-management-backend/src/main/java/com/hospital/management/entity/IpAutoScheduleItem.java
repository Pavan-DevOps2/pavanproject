package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ip_auto_schedule_items")
public class IpAutoScheduleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private IpAutoSchedule schedule;

    @Column(nullable = false, length = 120)
    private String department;

    @Column(nullable = false)
    private int maleTarget = 0;

    @Column(nullable = false)
    private int femaleTarget = 0;

    public int totalTarget() {
        return maleTarget + femaleTarget;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public IpAutoSchedule getSchedule() { return schedule; }
    public void setSchedule(IpAutoSchedule schedule) { this.schedule = schedule; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public int getMaleTarget() { return maleTarget; }
    public void setMaleTarget(int maleTarget) { this.maleTarget = maleTarget; }

    public int getFemaleTarget() { return femaleTarget; }
    public void setFemaleTarget(int femaleTarget) { this.femaleTarget = femaleTarget; }
}
