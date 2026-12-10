package com.hospital.management.entity;

import com.hospital.management.security.SecurityUtils;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bulk_auto_schedules")
public class BulkAutoSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private LocalTime startTime = LocalTime.of(9, 0);

    @Column(nullable = false)
    private LocalTime endTime = LocalTime.of(16, 0);

    @Column(nullable = false)
    private Integer intervalMinutes = 15;

    @Column(nullable = false, length = 64)
    private String activeDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY";

    private Integer minUnitsPerRun;

    @Column(nullable = false)
    private Integer maxUnitsPerRun = 20;

    @Column(nullable = false, columnDefinition = "boolean not null default true")
    private boolean spreadAcrossDepartments = true;

    @Column(nullable = false, columnDefinition = "integer not null default 25")
    private Integer minOldPercent = 25;

    @Column(nullable = false)
    private boolean enabled = true;

    private LocalDateTime lastRunAt;

    @Column(length = 80)
    private String createdBy;

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("specialization ASC")
    private List<BulkAutoScheduleItem> items = new ArrayList<>();

    @PrePersist
    void beforeInsert() {
        if (createdBy == null || createdBy.isBlank()) {
            createdBy = SecurityUtils.currentUsernameOrSystem();
        }
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void beforeUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public Integer getIntervalMinutes() { return intervalMinutes; }
    public void setIntervalMinutes(Integer intervalMinutes) { this.intervalMinutes = intervalMinutes; }

    public String getActiveDays() { return activeDays; }
    public void setActiveDays(String activeDays) { this.activeDays = activeDays; }

    public Integer getMinUnitsPerRun() { return minUnitsPerRun; }
    public void setMinUnitsPerRun(Integer minUnitsPerRun) { this.minUnitsPerRun = minUnitsPerRun; }

    public Integer getMaxUnitsPerRun() { return maxUnitsPerRun; }
    public void setMaxUnitsPerRun(Integer maxUnitsPerRun) { this.maxUnitsPerRun = maxUnitsPerRun; }

    public boolean isSpreadAcrossDepartments() { return spreadAcrossDepartments; }
    public void setSpreadAcrossDepartments(boolean spreadAcrossDepartments) { this.spreadAcrossDepartments = spreadAcrossDepartments; }

    public Integer getMinOldPercent() { return minOldPercent; }
    public void setMinOldPercent(Integer minOldPercent) { this.minOldPercent = minOldPercent; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getLastRunAt() { return lastRunAt; }
    public void setLastRunAt(LocalDateTime lastRunAt) { this.lastRunAt = lastRunAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<BulkAutoScheduleItem> getItems() { return items; }
    public void setItems(List<BulkAutoScheduleItem> items) { this.items = items; }
}
