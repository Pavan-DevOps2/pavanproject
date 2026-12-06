package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "nursing_mar_logs",
    indexes = {
        @Index(name = "idx_mar_order", columnList = "medication_order_id"),
        @Index(name = "idx_mar_ipid_date", columnList = "ipid, scheduledDate"),
        @Index(name = "idx_mar_status", columnList = "actionStatus")
    }
)
public class MedicationAdministration extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medication_order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mar_med_order"))
    private MedicationOrder medicationOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ip_admission_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mar_admission"))
    private IpAdmission ipAdmission;

    @Column(nullable = false, length = 32)
    private String ipid;

    @Column(nullable = false)
    private LocalDate scheduledDate;

    @Column(nullable = false, length = 24)
    private String scheduledTimeLabel = "08:00";

    @Column(nullable = false, length = 20)
    private String actionStatus = "DUE";

    @Column(nullable = false)
    private boolean prn = false;

    private LocalDateTime administeredAt;

    @Column(length = 80)
    private String administeredBy;

    @Column(length = 80)
    private String doseGiven;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicationOrder getMedicationOrder() { return medicationOrder; }
    public void setMedicationOrder(MedicationOrder medicationOrder) { this.medicationOrder = medicationOrder; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public String getScheduledTimeLabel() { return scheduledTimeLabel; }
    public void setScheduledTimeLabel(String scheduledTimeLabel) { this.scheduledTimeLabel = scheduledTimeLabel; }

    public String getActionStatus() { return actionStatus; }
    public void setActionStatus(String actionStatus) { this.actionStatus = actionStatus; }

    public boolean isPrn() { return prn; }
    public void setPrn(boolean prn) { this.prn = prn; }

    public LocalDateTime getAdministeredAt() { return administeredAt; }
    public void setAdministeredAt(LocalDateTime administeredAt) { this.administeredAt = administeredAt; }

    public String getAdministeredBy() { return administeredBy; }
    public void setAdministeredBy(String administeredBy) { this.administeredBy = administeredBy; }

    public String getDoseGiven() { return doseGiven; }
    public void setDoseGiven(String doseGiven) { this.doseGiven = doseGiven; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
