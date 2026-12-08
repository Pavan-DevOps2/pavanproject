package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bulk_auto_run_logs",
    indexes = {
        @Index(name = "idx_bulk_auto_run_at", columnList = "runAt"),
        @Index(name = "idx_bulk_auto_schedule_run", columnList = "scheduleId, runAt")
    }
)
public class BulkAutoRunLog {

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
    private int generatedTotal;

    @Column(nullable = false)
    private int newCount;

    @Column(nullable = false)
    private int oldCount;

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

    public int getGeneratedTotal() { return generatedTotal; }
    public void setGeneratedTotal(int generatedTotal) { this.generatedTotal = generatedTotal; }

    public int getNewCount() { return newCount; }
    public void setNewCount(int newCount) { this.newCount = newCount; }

    public int getOldCount() { return oldCount; }
    public void setOldCount(int oldCount) { this.oldCount = oldCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
