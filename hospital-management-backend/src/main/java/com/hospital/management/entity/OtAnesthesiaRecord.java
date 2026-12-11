package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_anesthesia_record",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_anesth_case", columnNames = "surgery_case_id")
    }
)
public class OtAnesthesiaRecord extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_anesth_case"))
    private OtSurgeryCase surgeryCase;

    @Column(nullable = false, length = 32)
    private String anesthesiaType = "GA"; // GA | SPINAL | EPIDURAL | CSE | REGIONAL | SEDATION | LOCAL

    @Column(length = 120)
    private String anesthetistName;

    private LocalDateTime calledFromWardAt;
    private LocalDateTime holdingArrivedAt;
    private LocalDateTime wheelInAt;
    private LocalDateTime inductionAt;
    private LocalDateTime intubationAt;
    private LocalDateTime incisionAt;
    private LocalDateTime closureAt;
    private LocalDateTime extubationAt;
    private LocalDateTime wheelOutAt;
    private LocalDateTime roomCleanedAt;

    @Column(length = 40)
    private String airwayDevice; // ETT | LMA | MASK | TRACHEOSTOMY | NONE_REGIONAL

    @Column(length = 40)
    private String ettSize;

    @Column(length = 400)
    private String inductionAgents;

    @Column(length = 400)
    private String maintenanceAgents;

    @Column(length = 400)
    private String regionalBlockDetails;

    private Integer ivFluidsMl = 0;

    private Integer estimatedBloodLossMl = 0;

    private Integer urineOutputMl = 0;

    private Integer bloodUnitsTransfused = 0;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String vitalsTimelineJson;

    @Column(length = 1000)
    private String intraOpDrugsNotes;

    @Column(length = 600)
    private String intraOpComplications;

    @Column(length = 120)
    private String anesthetistSignedBy;

    private LocalDateTime anesthetistSignedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public String getAnesthesiaType() { return anesthesiaType; }
    public void setAnesthesiaType(String anesthesiaType) { this.anesthesiaType = anesthesiaType; }

    public String getAnesthetistName() { return anesthetistName; }
    public void setAnesthetistName(String anesthetistName) { this.anesthetistName = anesthetistName; }

    public LocalDateTime getCalledFromWardAt() { return calledFromWardAt; }
    public void setCalledFromWardAt(LocalDateTime calledFromWardAt) { this.calledFromWardAt = calledFromWardAt; }

    public LocalDateTime getHoldingArrivedAt() { return holdingArrivedAt; }
    public void setHoldingArrivedAt(LocalDateTime holdingArrivedAt) { this.holdingArrivedAt = holdingArrivedAt; }

    public LocalDateTime getWheelInAt() { return wheelInAt; }
    public void setWheelInAt(LocalDateTime wheelInAt) { this.wheelInAt = wheelInAt; }

    public LocalDateTime getInductionAt() { return inductionAt; }
    public void setInductionAt(LocalDateTime inductionAt) { this.inductionAt = inductionAt; }

    public LocalDateTime getIntubationAt() { return intubationAt; }
    public void setIntubationAt(LocalDateTime intubationAt) { this.intubationAt = intubationAt; }

    public LocalDateTime getIncisionAt() { return incisionAt; }
    public void setIncisionAt(LocalDateTime incisionAt) { this.incisionAt = incisionAt; }

    public LocalDateTime getClosureAt() { return closureAt; }
    public void setClosureAt(LocalDateTime closureAt) { this.closureAt = closureAt; }

    public LocalDateTime getExtubationAt() { return extubationAt; }
    public void setExtubationAt(LocalDateTime extubationAt) { this.extubationAt = extubationAt; }

    public LocalDateTime getWheelOutAt() { return wheelOutAt; }
    public void setWheelOutAt(LocalDateTime wheelOutAt) { this.wheelOutAt = wheelOutAt; }

    public LocalDateTime getRoomCleanedAt() { return roomCleanedAt; }
    public void setRoomCleanedAt(LocalDateTime roomCleanedAt) { this.roomCleanedAt = roomCleanedAt; }

    public String getAirwayDevice() { return airwayDevice; }
    public void setAirwayDevice(String airwayDevice) { this.airwayDevice = airwayDevice; }

    public String getEttSize() { return ettSize; }
    public void setEttSize(String ettSize) { this.ettSize = ettSize; }

    public String getInductionAgents() { return inductionAgents; }
    public void setInductionAgents(String inductionAgents) { this.inductionAgents = inductionAgents; }

    public String getMaintenanceAgents() { return maintenanceAgents; }
    public void setMaintenanceAgents(String maintenanceAgents) { this.maintenanceAgents = maintenanceAgents; }

    public String getRegionalBlockDetails() { return regionalBlockDetails; }
    public void setRegionalBlockDetails(String regionalBlockDetails) { this.regionalBlockDetails = regionalBlockDetails; }

    public Integer getIvFluidsMl() { return ivFluidsMl; }
    public void setIvFluidsMl(Integer ivFluidsMl) { this.ivFluidsMl = ivFluidsMl; }

    public Integer getEstimatedBloodLossMl() { return estimatedBloodLossMl; }
    public void setEstimatedBloodLossMl(Integer estimatedBloodLossMl) { this.estimatedBloodLossMl = estimatedBloodLossMl; }

    public Integer getUrineOutputMl() { return urineOutputMl; }
    public void setUrineOutputMl(Integer urineOutputMl) { this.urineOutputMl = urineOutputMl; }

    public Integer getBloodUnitsTransfused() { return bloodUnitsTransfused; }
    public void setBloodUnitsTransfused(Integer bloodUnitsTransfused) { this.bloodUnitsTransfused = bloodUnitsTransfused; }

    public String getVitalsTimelineJson() { return vitalsTimelineJson; }
    public void setVitalsTimelineJson(String vitalsTimelineJson) { this.vitalsTimelineJson = vitalsTimelineJson; }

    public String getIntraOpDrugsNotes() { return intraOpDrugsNotes; }
    public void setIntraOpDrugsNotes(String intraOpDrugsNotes) { this.intraOpDrugsNotes = intraOpDrugsNotes; }

    public String getIntraOpComplications() { return intraOpComplications; }
    public void setIntraOpComplications(String intraOpComplications) { this.intraOpComplications = intraOpComplications; }

    public String getAnesthetistSignedBy() { return anesthetistSignedBy; }
    public void setAnesthetistSignedBy(String anesthetistSignedBy) { this.anesthetistSignedBy = anesthetistSignedBy; }

    public LocalDateTime getAnesthetistSignedAt() { return anesthetistSignedAt; }
    public void setAnesthetistSignedAt(LocalDateTime anesthetistSignedAt) { this.anesthetistSignedAt = anesthetistSignedAt; }
}
