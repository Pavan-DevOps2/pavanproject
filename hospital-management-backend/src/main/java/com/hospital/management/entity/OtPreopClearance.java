package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_preop_clearance",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_preop_case", columnNames = "surgery_case_id")
    }
)
public class OtPreopClearance extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_preop_case"))
    private OtSurgeryCase surgeryCase;

    @Column(nullable = false)
    private boolean surgicalConsentSigned = false;

    @Column(nullable = false)
    private boolean anesthesiaConsentSigned = false;

    @Column(nullable = false)
    private boolean highRiskConsentSigned = false;

    @Column(nullable = false)
    private boolean bloodConsentSigned = false;

    @Column(length = 120)
    private String consentSignatory;

    @Column(length = 60)
    private String consentRelation;

    @Column(length = 120)
    private String consentWitness;

    private LocalDateTime consentSignedAt;

    @Column(nullable = false)
    private boolean siteMarked = false;

    @Column(length = 120)
    private String siteMarkedBy;

    @Column(nullable = false)
    private boolean npoVerified = false;

    @Column(nullable = false)
    private boolean skinPrepDone = false;

    @Column(nullable = false)
    private boolean jewelryDenturesRemoved = false;

    @Column(nullable = false)
    private boolean idBandVerified = false;

    @Column(nullable = false)
    private boolean ivAccessPatent = false;

    @Column(nullable = false)
    private boolean preOpAntibioticGiven = false;

    @Column(length = 160)
    private String preOpAntibioticName;

    @Column(nullable = false)
    private boolean labCleared = false;

    @Column(nullable = false)
    private boolean radiologyCleared = false;

    @Column(nullable = false)
    private boolean bloodReserved = false;

    @Column(nullable = false)
    private boolean billingCleared = false;

    @Column(nullable = false)
    private boolean emergencyOverride = false;

    @Column(length = 400)
    private String overrideReason;

    @Column(length = 120)
    private String wardNurseClearedBy;

    private LocalDateTime wardNurseClearedAt;

    @Column(length = 600)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public boolean isSurgicalConsentSigned() { return surgicalConsentSigned; }
    public void setSurgicalConsentSigned(boolean surgicalConsentSigned) { this.surgicalConsentSigned = surgicalConsentSigned; }

    public boolean isAnesthesiaConsentSigned() { return anesthesiaConsentSigned; }
    public void setAnesthesiaConsentSigned(boolean anesthesiaConsentSigned) { this.anesthesiaConsentSigned = anesthesiaConsentSigned; }

    public boolean isHighRiskConsentSigned() { return highRiskConsentSigned; }
    public void setHighRiskConsentSigned(boolean highRiskConsentSigned) { this.highRiskConsentSigned = highRiskConsentSigned; }

    public boolean isBloodConsentSigned() { return bloodConsentSigned; }
    public void setBloodConsentSigned(boolean bloodConsentSigned) { this.bloodConsentSigned = bloodConsentSigned; }

    public String getConsentSignatory() { return consentSignatory; }
    public void setConsentSignatory(String consentSignatory) { this.consentSignatory = consentSignatory; }

    public String getConsentRelation() { return consentRelation; }
    public void setConsentRelation(String consentRelation) { this.consentRelation = consentRelation; }

    public String getConsentWitness() { return consentWitness; }
    public void setConsentWitness(String consentWitness) { this.consentWitness = consentWitness; }

    public LocalDateTime getConsentSignedAt() { return consentSignedAt; }
    public void setConsentSignedAt(LocalDateTime consentSignedAt) { this.consentSignedAt = consentSignedAt; }

    public boolean isSiteMarked() { return siteMarked; }
    public void setSiteMarked(boolean siteMarked) { this.siteMarked = siteMarked; }

    public String getSiteMarkedBy() { return siteMarkedBy; }
    public void setSiteMarkedBy(String siteMarkedBy) { this.siteMarkedBy = siteMarkedBy; }

    public boolean isNpoVerified() { return npoVerified; }
    public void setNpoVerified(boolean npoVerified) { this.npoVerified = npoVerified; }

    public boolean isSkinPrepDone() { return skinPrepDone; }
    public void setSkinPrepDone(boolean skinPrepDone) { this.skinPrepDone = skinPrepDone; }

    public boolean isJewelryDenturesRemoved() { return jewelryDenturesRemoved; }
    public void setJewelryDenturesRemoved(boolean jewelryDenturesRemoved) { this.jewelryDenturesRemoved = jewelryDenturesRemoved; }

    public boolean isIdBandVerified() { return idBandVerified; }
    public void setIdBandVerified(boolean idBandVerified) { this.idBandVerified = idBandVerified; }

    public boolean isIvAccessPatent() { return ivAccessPatent; }
    public void setIvAccessPatent(boolean ivAccessPatent) { this.ivAccessPatent = ivAccessPatent; }

    public boolean isPreOpAntibioticGiven() { return preOpAntibioticGiven; }
    public void setPreOpAntibioticGiven(boolean preOpAntibioticGiven) { this.preOpAntibioticGiven = preOpAntibioticGiven; }

    public String getPreOpAntibioticName() { return preOpAntibioticName; }
    public void setPreOpAntibioticName(String preOpAntibioticName) { this.preOpAntibioticName = preOpAntibioticName; }

    public boolean isLabCleared() { return labCleared; }
    public void setLabCleared(boolean labCleared) { this.labCleared = labCleared; }

    public boolean isRadiologyCleared() { return radiologyCleared; }
    public void setRadiologyCleared(boolean radiologyCleared) { this.radiologyCleared = radiologyCleared; }

    public boolean isBloodReserved() { return bloodReserved; }
    public void setBloodReserved(boolean bloodReserved) { this.bloodReserved = bloodReserved; }

    public boolean isBillingCleared() { return billingCleared; }
    public void setBillingCleared(boolean billingCleared) { this.billingCleared = billingCleared; }

    public boolean isEmergencyOverride() { return emergencyOverride; }
    public void setEmergencyOverride(boolean emergencyOverride) { this.emergencyOverride = emergencyOverride; }

    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }

    public String getWardNurseClearedBy() { return wardNurseClearedBy; }
    public void setWardNurseClearedBy(String wardNurseClearedBy) { this.wardNurseClearedBy = wardNurseClearedBy; }

    public LocalDateTime getWardNurseClearedAt() { return wardNurseClearedAt; }
    public void setWardNurseClearedAt(LocalDateTime wardNurseClearedAt) { this.wardNurseClearedAt = wardNurseClearedAt; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
