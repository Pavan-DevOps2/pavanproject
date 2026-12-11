package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_safety_checklist",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_who_case", columnNames = "surgery_case_id")
    }
)
public class OtSafetyChecklist extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_who_case"))
    private OtSurgeryCase surgeryCase;

    // Phase 1: Sign In (Before Induction)
    @Column(nullable = false)
    private boolean signInCompleted = false;
    @Column(nullable = false)
    private boolean signInIdentityConsentConfirmed = false;
    @Column(nullable = false)
    private boolean signInSiteMarkedConfirmed = false;
    @Column(nullable = false)
    private boolean signInAnesthesiaMachineChecked = false;
    @Column(nullable = false)
    private boolean signInPulseOximeterOn = false;
    @Column(nullable = false)
    private boolean signInAllergyChecked = false;
    @Column(nullable = false)
    private boolean signInAirwayRiskChecked = false;
    @Column(nullable = false)
    private boolean signInBloodLossRiskChecked = false;
    @Column(length = 120)
    private String signInBy;
    private LocalDateTime signInAt;

    // Phase 2: Time Out (Before Skin Incision)
    @Column(nullable = false)
    private boolean timeOutCompleted = false;
    @Column(nullable = false)
    private boolean timeOutTeamIntroduced = false;
    @Column(nullable = false)
    private boolean timeOutPatientSiteConfirmed = false;
    @Column(nullable = false)
    private boolean timeOutCriticalEventsReviewed = false;
    @Column(nullable = false)
    private boolean timeOutAntibioticWithin60Min = false;
    @Column(nullable = false)
    private boolean timeOutImagingDisplayed = false;
    @Column(nullable = false)
    private boolean timeOutCssdSterilityVerified = false;
    @Column(length = 120)
    private String timeOutBy;
    private LocalDateTime timeOutAt;

    // Phase 3: Sign Out (Before Patient Leaves OT)
    @Column(nullable = false)
    private boolean signOutCompleted = false;
    @Column(nullable = false)
    private boolean signOutProcedureRecorded = false;
    @Column(nullable = false)
    private boolean signOutEquipmentIssuesChecked = false;
    @Column(nullable = false)
    private boolean signOutRecoveryConcernsReviewed = false;
    @Column(nullable = false)
    private boolean signOutSpecimensLabeled = false;

    @Column(nullable = false)
    private Integer spongeCountInitial = 0;
    @Column(nullable = false)
    private Integer spongeCountAdded = 0;
    @Column(nullable = false)
    private Integer spongeCountFinal = 0;

    @Column(nullable = false)
    private Integer instrumentCountInitial = 0;
    @Column(nullable = false)
    private Integer instrumentCountAdded = 0;
    @Column(nullable = false)
    private Integer instrumentCountFinal = 0;

    @Column(nullable = false)
    private Integer needleCountInitial = 0;
    @Column(nullable = false)
    private Integer needleCountAdded = 0;
    @Column(nullable = false)
    private Integer needleCountFinal = 0;

    @Column(nullable = false)
    private boolean countReconciled = false;

    @Column(length = 500)
    private String countDiscrepancyNotes;

    @Column(length = 120)
    private String signOutBy;
    private LocalDateTime signOutAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public boolean isSignInCompleted() { return signInCompleted; }
    public void setSignInCompleted(boolean signInCompleted) { this.signInCompleted = signInCompleted; }

    public boolean isSignInIdentityConsentConfirmed() { return signInIdentityConsentConfirmed; }
    public void setSignInIdentityConsentConfirmed(boolean v) { this.signInIdentityConsentConfirmed = v; }

    public boolean isSignInSiteMarkedConfirmed() { return signInSiteMarkedConfirmed; }
    public void setSignInSiteMarkedConfirmed(boolean v) { this.signInSiteMarkedConfirmed = v; }

    public boolean isSignInAnesthesiaMachineChecked() { return signInAnesthesiaMachineChecked; }
    public void setSignInAnesthesiaMachineChecked(boolean v) { this.signInAnesthesiaMachineChecked = v; }

    public boolean isSignInPulseOximeterOn() { return signInPulseOximeterOn; }
    public void setSignInPulseOximeterOn(boolean v) { this.signInPulseOximeterOn = v; }

    public boolean isSignInAllergyChecked() { return signInAllergyChecked; }
    public void setSignInAllergyChecked(boolean v) { this.signInAllergyChecked = v; }

    public boolean isSignInAirwayRiskChecked() { return signInAirwayRiskChecked; }
    public void setSignInAirwayRiskChecked(boolean v) { this.signInAirwayRiskChecked = v; }

    public boolean isSignInBloodLossRiskChecked() { return signInBloodLossRiskChecked; }
    public void setSignInBloodLossRiskChecked(boolean v) { this.signInBloodLossRiskChecked = v; }

    public String getSignInBy() { return signInBy; }
    public void setSignInBy(String signInBy) { this.signInBy = signInBy; }

    public LocalDateTime getSignInAt() { return signInAt; }
    public void setSignInAt(LocalDateTime signInAt) { this.signInAt = signInAt; }

    public boolean isTimeOutCompleted() { return timeOutCompleted; }
    public void setTimeOutCompleted(boolean timeOutCompleted) { this.timeOutCompleted = timeOutCompleted; }

    public boolean isTimeOutTeamIntroduced() { return timeOutTeamIntroduced; }
    public void setTimeOutTeamIntroduced(boolean v) { this.timeOutTeamIntroduced = v; }

    public boolean isTimeOutPatientSiteConfirmed() { return timeOutPatientSiteConfirmed; }
    public void setTimeOutPatientSiteConfirmed(boolean v) { this.timeOutPatientSiteConfirmed = v; }

    public boolean isTimeOutCriticalEventsReviewed() { return timeOutCriticalEventsReviewed; }
    public void setTimeOutCriticalEventsReviewed(boolean v) { this.timeOutCriticalEventsReviewed = v; }

    public boolean isTimeOutAntibioticWithin60Min() { return timeOutAntibioticWithin60Min; }
    public void setTimeOutAntibioticWithin60Min(boolean v) { this.timeOutAntibioticWithin60Min = v; }

    public boolean isTimeOutImagingDisplayed() { return timeOutImagingDisplayed; }
    public void setTimeOutImagingDisplayed(boolean v) { this.timeOutImagingDisplayed = v; }

    public boolean isTimeOutCssdSterilityVerified() { return timeOutCssdSterilityVerified; }
    public void setTimeOutCssdSterilityVerified(boolean v) { this.timeOutCssdSterilityVerified = v; }

    public String getTimeOutBy() { return timeOutBy; }
    public void setTimeOutBy(String timeOutBy) { this.timeOutBy = timeOutBy; }

    public LocalDateTime getTimeOutAt() { return timeOutAt; }
    public void setTimeOutAt(LocalDateTime timeOutAt) { this.timeOutAt = timeOutAt; }

    public boolean isSignOutCompleted() { return signOutCompleted; }
    public void setSignOutCompleted(boolean signOutCompleted) { this.signOutCompleted = signOutCompleted; }

    public boolean isSignOutProcedureRecorded() { return signOutProcedureRecorded; }
    public void setSignOutProcedureRecorded(boolean v) { this.signOutProcedureRecorded = v; }

    public boolean isSignOutEquipmentIssuesChecked() { return signOutEquipmentIssuesChecked; }
    public void setSignOutEquipmentIssuesChecked(boolean v) { this.signOutEquipmentIssuesChecked = v; }

    public boolean isSignOutRecoveryConcernsReviewed() { return signOutRecoveryConcernsReviewed; }
    public void setSignOutRecoveryConcernsReviewed(boolean v) { this.signOutRecoveryConcernsReviewed = v; }

    public boolean isSignOutSpecimensLabeled() { return signOutSpecimensLabeled; }
    public void setSignOutSpecimensLabeled(boolean v) { this.signOutSpecimensLabeled = v; }

    public Integer getSpongeCountInitial() { return spongeCountInitial; }
    public void setSpongeCountInitial(Integer spongeCountInitial) { this.spongeCountInitial = spongeCountInitial; }

    public Integer getSpongeCountAdded() { return spongeCountAdded; }
    public void setSpongeCountAdded(Integer spongeCountAdded) { this.spongeCountAdded = spongeCountAdded; }

    public Integer getSpongeCountFinal() { return spongeCountFinal; }
    public void setSpongeCountFinal(Integer spongeCountFinal) { this.spongeCountFinal = spongeCountFinal; }

    public Integer getInstrumentCountInitial() { return instrumentCountInitial; }
    public void setInstrumentCountInitial(Integer instrumentCountInitial) { this.instrumentCountInitial = instrumentCountInitial; }

    public Integer getInstrumentCountAdded() { return instrumentCountAdded; }
    public void setInstrumentCountAdded(Integer instrumentCountAdded) { this.instrumentCountAdded = instrumentCountAdded; }

    public Integer getInstrumentCountFinal() { return instrumentCountFinal; }
    public void setInstrumentCountFinal(Integer instrumentCountFinal) { this.instrumentCountFinal = instrumentCountFinal; }

    public Integer getNeedleCountInitial() { return needleCountInitial; }
    public void setNeedleCountInitial(Integer needleCountInitial) { this.needleCountInitial = needleCountInitial; }

    public Integer getNeedleCountAdded() { return needleCountAdded; }
    public void setNeedleCountAdded(Integer needleCountAdded) { this.needleCountAdded = needleCountAdded; }

    public Integer getNeedleCountFinal() { return needleCountFinal; }
    public void setNeedleCountFinal(Integer needleCountFinal) { this.needleCountFinal = needleCountFinal; }

    public boolean isCountReconciled() { return countReconciled; }
    public void setCountReconciled(boolean countReconciled) { this.countReconciled = countReconciled; }

    public String getCountDiscrepancyNotes() { return countDiscrepancyNotes; }
    public void setCountDiscrepancyNotes(String countDiscrepancyNotes) { this.countDiscrepancyNotes = countDiscrepancyNotes; }

    public String getSignOutBy() { return signOutBy; }
    public void setSignOutBy(String signOutBy) { this.signOutBy = signOutBy; }

    public LocalDateTime getSignOutAt() { return signOutAt; }
    public void setSignOutAt(LocalDateTime signOutAt) { this.signOutAt = signOutAt; }
}
