package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ip_auto_run_logs",
    indexes = {
        @Index(name = "idx_ip_auto_run_at", columnList = "runAt"),
        @Index(name = "idx_ip_auto_sched_run", columnList = "scheduleId, runAt")
    }
)
public class IpAutoRunLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long scheduleId;

    @Column(nullable = false, length = 120)
    private String scheduleName;

    @Column(nullable = false)
    private LocalDateTime runAt;

    @Column(nullable = false, length = 24)
    private String triggerType;

    @Column(nullable = false)
    private int targetOccupancyPct;

    @Column(nullable = false)
    private long totalActiveBeds;

    @Column(nullable = false)
    private long occupiedBefore;

    @Column(nullable = false)
    private long occupiedAfter;

    @Column(nullable = false)
    private double occupancyBeforePct;

    @Column(nullable = false)
    private double occupancyAfterPct;

    @Column(nullable = false)
    private int daysProgressedCount;

    @Column(nullable = false)
    private int dischargedCount;

    @Column(nullable = false)
    private int admittedCount;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(length = 2000)
    private String summaryText;

    @Column(length = 1000)
    private String errorMessage;

    @PrePersist
    void beforeInsert() {
        if (runAt == null) runAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }

    public String getScheduleName() { return scheduleName; }
    public void setScheduleName(String scheduleName) { this.scheduleName = scheduleName; }

    public LocalDateTime getRunAt() { return runAt; }
    public void setRunAt(LocalDateTime runAt) { this.runAt = runAt; }

    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

    public int getTargetOccupancyPct() { return targetOccupancyPct; }
    public void setTargetOccupancyPct(int targetOccupancyPct) { this.targetOccupancyPct = targetOccupancyPct; }

    public long getTotalActiveBeds() { return totalActiveBeds; }
    public void setTotalActiveBeds(long totalActiveBeds) { this.totalActiveBeds = totalActiveBeds; }

    public long getOccupiedBefore() { return occupiedBefore; }
    public void setOccupiedBefore(long occupiedBefore) { this.occupiedBefore = occupiedBefore; }

    public long getOccupiedAfter() { return occupiedAfter; }
    public void setOccupiedAfter(long occupiedAfter) { this.occupiedAfter = occupiedAfter; }

    public double getOccupancyBeforePct() { return occupancyBeforePct; }
    public void setOccupancyBeforePct(double occupancyBeforePct) { this.occupancyBeforePct = occupancyBeforePct; }

    public double getOccupancyAfterPct() { return occupancyAfterPct; }
    public void setOccupancyAfterPct(double occupancyAfterPct) { this.occupancyAfterPct = occupancyAfterPct; }

    public int getDaysProgressedCount() { return daysProgressedCount; }
    public void setDaysProgressedCount(int daysProgressedCount) { this.daysProgressedCount = daysProgressedCount; }

    public int getDischargedCount() { return dischargedCount; }
    public void setDischargedCount(int dischargedCount) { this.dischargedCount = dischargedCount; }

    public int getAdmittedCount() { return admittedCount; }
    public void setAdmittedCount(int admittedCount) { this.admittedCount = admittedCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
