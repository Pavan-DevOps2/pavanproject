package com.hospital.management.entity;

import com.hospital.management.security.SecurityUtils;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "diagnostic_auto_schedules",
    indexes = {
        @Index(name = "idx_diag_sched_type_enc", columnList = "diagnosticType, encounterType, enabled")
    }
)
public class DiagnosticAutoSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 16)
    private String diagnosticType = "LAB"; // LAB | RADIOLOGY

    @Column(nullable = false, length = 8)
    private String encounterType = "OP"; // OP | IP

    @Column(nullable = false, length = 16)
    private String sourceFilter = "SYSTEM"; // SYSTEM | ACTUAL | ALL

    @Column(nullable = false)
    private LocalTime startTime = LocalTime.of(9, 0);

    @Column(nullable = false)
    private LocalTime endTime = LocalTime.of(17, 0);

    @Column(nullable = false)
    private Integer intervalMinutes = 20;

    @Column(nullable = false, length = 64)
    private String activeDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY";

    @Column(nullable = false)
    private Integer targetCoveragePercent = 60;

    private Integer minOrdersPerRun;

    @Column(nullable = false)
    private Integer maxOrdersPerRun = 15;

    @Column(nullable = false, columnDefinition = "boolean not null default true")
    private boolean spreadAcrossItems = true;

    @Column(nullable = false, length = 24)
    private String pickMode = "RANDOM_SUBSET"; // ALL_SELECTED | RANDOM_SUBSET

    @Column(nullable = false)
    private Integer minItemsPerOrder = 1;

    @Column(nullable = false)
    private Integer maxItemsPerOrder = 3;

    @Column(nullable = false, length = 2000)
    private String itemIdsCsv = "";

    @Column(nullable = false)
    private boolean skipExisting = true;

    @Column(length = 80)
    private String enteredOrPerformedBy;

    @Column(length = 80)
    private String verifiedBy;

    @Column(nullable = false)
    private boolean enabled = true;

    private LocalDateTime lastRunAt;

    @Column(length = 80)
    private String createdBy;

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("itemName ASC")
    private List<DiagnosticAutoScheduleItem> items = new ArrayList<>();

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

    public String getDiagnosticType() { return diagnosticType; }
    public void setDiagnosticType(String diagnosticType) { this.diagnosticType = diagnosticType; }

    public String getEncounterType() { return encounterType; }
    public void setEncounterType(String encounterType) { this.encounterType = encounterType; }

    public String getSourceFilter() { return sourceFilter; }
    public void setSourceFilter(String sourceFilter) { this.sourceFilter = sourceFilter; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public Integer getIntervalMinutes() { return intervalMinutes; }
    public void setIntervalMinutes(Integer intervalMinutes) { this.intervalMinutes = intervalMinutes; }

    public String getActiveDays() { return activeDays; }
    public void setActiveDays(String activeDays) { this.activeDays = activeDays; }

    public Integer getTargetCoveragePercent() { return targetCoveragePercent; }
    public void setTargetCoveragePercent(Integer targetCoveragePercent) { this.targetCoveragePercent = targetCoveragePercent; }

    public Integer getMinOrdersPerRun() { return minOrdersPerRun; }
    public void setMinOrdersPerRun(Integer minOrdersPerRun) { this.minOrdersPerRun = minOrdersPerRun; }

    public Integer getMaxOrdersPerRun() { return maxOrdersPerRun; }
    public void setMaxOrdersPerRun(Integer maxOrdersPerRun) { this.maxOrdersPerRun = maxOrdersPerRun; }

    public boolean isSpreadAcrossItems() { return spreadAcrossItems; }
    public void setSpreadAcrossItems(boolean spreadAcrossItems) { this.spreadAcrossItems = spreadAcrossItems; }

    public String getPickMode() { return pickMode; }
    public void setPickMode(String pickMode) { this.pickMode = pickMode; }

    public Integer getMinItemsPerOrder() { return minItemsPerOrder; }
    public void setMinItemsPerOrder(Integer minItemsPerOrder) { this.minItemsPerOrder = minItemsPerOrder; }

    public Integer getMaxItemsPerOrder() { return maxItemsPerOrder; }
    public void setMaxItemsPerOrder(Integer maxItemsPerOrder) { this.maxItemsPerOrder = maxItemsPerOrder; }

    public String getItemIdsCsv() { return itemIdsCsv; }
    public void setItemIdsCsv(String itemIdsCsv) { this.itemIdsCsv = itemIdsCsv; }

    public boolean isSkipExisting() { return skipExisting; }
    public void setSkipExisting(boolean skipExisting) { this.skipExisting = skipExisting; }

    public String getEnteredOrPerformedBy() { return enteredOrPerformedBy; }
    public void setEnteredOrPerformedBy(String enteredOrPerformedBy) { this.enteredOrPerformedBy = enteredOrPerformedBy; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getLastRunAt() { return lastRunAt; }
    public void setLastRunAt(LocalDateTime lastRunAt) { this.lastRunAt = lastRunAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<DiagnosticAutoScheduleItem> getItems() { return items; }
    public void setItems(List<DiagnosticAutoScheduleItem> items) { this.items = items; }
}
