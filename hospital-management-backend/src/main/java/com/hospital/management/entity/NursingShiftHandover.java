package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "nursing_shift_handovers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_nsh_code", columnNames = "handoverCode")
    },
    indexes = {
        @Index(name = "idx_nsh_date_ward", columnList = "shiftDate, wardName"),
        @Index(name = "idx_nsh_status", columnList = "status")
    }
)
public class NursingShiftHandover extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String handoverCode;

    @Column(nullable = false)
    private LocalDate shiftDate;

    @Column(nullable = false, length = 20)
    private String shiftType = "MORNING";

    @Column(nullable = false, length = 80)
    private String wardName;

    @Column(nullable = false, length = 80)
    private String outgoingNurse;

    @Column(length = 80)
    private String incomingNurse;

    private LocalDateTime submittedAt;
    private LocalDateTime acknowledgedAt;

    private int admittedCount = 0;
    private int criticalCount = 0;

    @Column(length = 2000)
    private String wardSummaryNotes;

    @Column(nullable = false, length = 24)
    private String status = "DRAFT";

    @OneToMany(mappedBy = "handover", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("bedNumber asc, id asc")
    private List<NursingHandoverItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHandoverCode() { return handoverCode; }
    public void setHandoverCode(String handoverCode) { this.handoverCode = handoverCode; }

    public LocalDate getShiftDate() { return shiftDate; }
    public void setShiftDate(LocalDate shiftDate) { this.shiftDate = shiftDate; }

    public String getShiftType() { return shiftType; }
    public void setShiftType(String shiftType) { this.shiftType = shiftType; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getOutgoingNurse() { return outgoingNurse; }
    public void setOutgoingNurse(String outgoingNurse) { this.outgoingNurse = outgoingNurse; }

    public String getIncomingNurse() { return incomingNurse; }
    public void setIncomingNurse(String incomingNurse) { this.incomingNurse = incomingNurse; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }

    public int getAdmittedCount() { return admittedCount; }
    public void setAdmittedCount(int admittedCount) { this.admittedCount = admittedCount; }

    public int getCriticalCount() { return criticalCount; }
    public void setCriticalCount(int criticalCount) { this.criticalCount = criticalCount; }

    public String getWardSummaryNotes() { return wardSummaryNotes; }
    public void setWardSummaryNotes(String wardSummaryNotes) { this.wardSummaryNotes = wardSummaryNotes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<NursingHandoverItem> getItems() { return items; }
    public void setItems(List<NursingHandoverItem> items) { this.items = items; }
}
