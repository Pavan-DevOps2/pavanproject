package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "diagnostic_auto_run_logs",
    indexes = {
        @Index(name = "idx_diag_auto_run_at", columnList = "runAt"),
        @Index(name = "idx_diag_auto_sched_run", columnList = "scheduleId, runAt")
    }
)
public class DiagnosticAutoRunLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long scheduleId;

    @Column(nullable = false, length = 120)
    private String scheduleName;

    @Column(nullable = false, length = 16)
    private String diagnosticType;

    @Column(nullable = false, length = 8)
    private String encounterType;

    @Column(nullable = false)
    private LocalDateTime runAt;

    @Column(nullable = false, length = 24)
    private String triggerType;

    @Column(nullable = false)
    private int ordersCreated;

    @Column(nullable = false)
    private int itemsReported;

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

    public String getDiagnosticType() { return diagnosticType; }
    public void setDiagnosticType(String diagnosticType) { this.diagnosticType = diagnosticType; }

    public String getEncounterType() { return encounterType; }
    public void setEncounterType(String encounterType) { this.encounterType = encounterType; }

    public LocalDateTime getRunAt() { return runAt; }
    public void setRunAt(LocalDateTime runAt) { this.runAt = runAt; }

    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

    public int getOrdersCreated() { return ordersCreated; }
    public void setOrdersCreated(int ordersCreated) { this.ordersCreated = ordersCreated; }

    public int getItemsReported() { return itemsReported; }
    public void setItemsReported(int itemsReported) { this.itemsReported = itemsReported; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
