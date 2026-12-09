package com.hospital.management.entity;

import com.hospital.management.security.SecurityUtils;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ip_auto_schedules")
public class IpAutoSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private LocalTime startTime = LocalTime.of(8, 0);

    @Column(nullable = false)
    private LocalTime endTime = LocalTime.of(20, 0);

    @Column(nullable = false)
    private Integer intervalMinutes = 30;

    @Column(nullable = false, length = 64)
    private String activeDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY,SUNDAY";

    @Column(nullable = false)
    private Integer minOccupancyPercent = 80; // 75 | 80 | 85 | 90

    @Column(nullable = false)
    private boolean autoDischargeEnabled = true;

    @Column(nullable = false)
    private Integer minStayHours = 24;

    @Column(nullable = false)
    private Integer maxAdmissionsPerRun = 15;

    @Column(nullable = false)
    private Integer maxDischargesPerRun = 10;

    @Column(nullable = false)
    private boolean createDischargeSummary = true;

    @Column(nullable = false)
    private boolean spreadAcrossDepartments = true;

    @Column(length = 1000)
    private String preferredDepartmentsCsv;

    @Column(nullable = false)
    private boolean enabled = true;

    private LocalDateTime lastRunAt;

    @Column(length = 80)
    private String createdBy;

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("department ASC")
    private List<IpAutoScheduleItem> items = new ArrayList<>();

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

    public Integer getMinOccupancyPercent() { return minOccupancyPercent; }
    public void setMinOccupancyPercent(Integer minOccupancyPercent) { this.minOccupancyPercent = minOccupancyPercent; }

    public boolean isAutoDischargeEnabled() { return autoDischargeEnabled; }
    public void setAutoDischargeEnabled(boolean autoDischargeEnabled) { this.autoDischargeEnabled = autoDischargeEnabled; }

    public Integer getMinStayHours() { return minStayHours; }
    public void setMinStayHours(Integer minStayHours) { this.minStayHours = minStayHours; }

    public Integer getMaxAdmissionsPerRun() { return maxAdmissionsPerRun; }
    public void setMaxAdmissionsPerRun(Integer maxAdmissionsPerRun) { this.maxAdmissionsPerRun = maxAdmissionsPerRun; }

    public Integer getMaxDischargesPerRun() { return maxDischargesPerRun; }
    public void setMaxDischargesPerRun(Integer maxDischargesPerRun) { this.maxDischargesPerRun = maxDischargesPerRun; }

    public boolean isCreateDischargeSummary() { return createDischargeSummary; }
    public void setCreateDischargeSummary(boolean createDischargeSummary) { this.createDischargeSummary = createDischargeSummary; }

    public boolean isSpreadAcrossDepartments() { return spreadAcrossDepartments; }
    public void setSpreadAcrossDepartments(boolean spreadAcrossDepartments) { this.spreadAcrossDepartments = spreadAcrossDepartments; }

    public String getPreferredDepartmentsCsv() { return preferredDepartmentsCsv; }
    public void setPreferredDepartmentsCsv(String preferredDepartmentsCsv) { this.preferredDepartmentsCsv = preferredDepartmentsCsv; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getLastRunAt() { return lastRunAt; }
    public void setLastRunAt(LocalDateTime lastRunAt) { this.lastRunAt = lastRunAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<IpAutoScheduleItem> getItems() { return items; }
    public void setItems(List<IpAutoScheduleItem> items) { this.items = items; }
}
