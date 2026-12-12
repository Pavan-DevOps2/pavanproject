package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_surgery_case",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_case_no", columnNames = "otCaseNo")
    },
    indexes = {
        @Index(name = "idx_ot_case_date_status", columnList = "scheduledDate, status"),
        @Index(name = "idx_ot_case_room_start", columnList = "ot_room_id, scheduledStart"),
        @Index(name = "idx_ot_case_ipid", columnList = "ipid"),
        @Index(name = "idx_ot_case_opid", columnList = "opid"),
        @Index(name = "idx_ot_case_pmrn", columnList = "pmrn")
    }
)
public class OtSurgeryCase extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String otCaseNo;

    @Column(nullable = false, length = 8)
    private String encounterType = "IP"; // IP | OP

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_case_patient"))
    private Patient patient;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_ot_case_admission"))
    private IpAdmission ipAdmission;

    @Column(length = 32)
    private String ipid;

    @Column(length = 80)
    private String wardName;

    @Column(length = 32)
    private String bedNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consultation_id", foreignKey = @ForeignKey(name = "fk_ot_case_consult"))
    private OpConsultation consultation;

    @Column(length = 32)
    private String opid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "procedure_id", foreignKey = @ForeignKey(name = "fk_ot_case_procedure"))
    private OtProcedureMaster procedure;

    @Column(length = 32)
    private String procedureCode;

    @Column(nullable = false, length = 200)
    private String procedureName;

    @Column(length = 400)
    private String secondaryProcedures;

    @Column(nullable = false, length = 80)
    private String specialty;

    @Column(nullable = false, length = 80)
    private String laterality = "NA"; // LEFT | RIGHT | BILATERAL | NA | custom typed

    @Column(nullable = false, length = 16)
    private String priority = "ELECTIVE"; // ELECTIVE | URGENT | EMERGENCY

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ot_room_id", foreignKey = @ForeignKey(name = "fk_ot_case_room"))
    private OtRoom otRoom;

    @Column(length = 32)
    private String otRoomCode;

    @Column(length = 120)
    private String otRoomName;

    private LocalDate scheduledDate;

    private LocalDateTime scheduledStart;

    private LocalDateTime scheduledEnd;

    @Column(nullable = false)
    private Integer estimatedDurationMinutes = 90;

    @Column(nullable = false, length = 120)
    private String primarySurgeon;

    @Column(length = 120)
    private String assistantSurgeon;

    @Column(length = 120)
    private String anesthetist;

    @Column(length = 120)
    private String scrubNurse;

    @Column(length = 120)
    private String circulatingNurse;

    @Column(length = 400)
    private String requiredEquipment;

    @Column(length = 300)
    private String bloodRequirementNotes;

    @Column(length = 500)
    private String preOpDiagnosis;

    @Column(length = 300)
    private String npoInstruction;

    @Column(length = 800)
    private String remarks;

    @Column(nullable = false, length = 28)
    private String status = "REQUESTED";
    // REQUESTED | SCHEDULED | PRE_OP_HOLDING | IN_OT | SURGERY_STARTED | SURGERY_COMPLETED | RECOVERY_PACU | TRANSFERRED_TO_WARD | POSTPONED | CANCELLED

    @Column(length = 400)
    private String cancellationReason;

    @Column(length = 80)
    private String cancelledBy;

    private LocalDateTime cancelledAt;

    @Column(nullable = false, length = 24)
    private String billingMode = "PACKAGE"; // PACKAGE | ITEMIZED | AAROGYASRI | EHS | INSURANCE

    @Column(nullable = false, length = 16)
    private String billingStatus = "UNBILLED"; // UNBILLED | BILLED | FREE

    @Column(length = 40)
    private String billRefNo;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal billedAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean postToBilling = true;

    @Column(length = 16)
    private String dataSource = "ACTUAL";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOtCaseNo() { return otCaseNo; }
    public void setOtCaseNo(String otCaseNo) { this.otCaseNo = otCaseNo; }

    public String getEncounterType() { return encounterType; }
    public void setEncounterType(String encounterType) { this.encounterType = encounterType; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public OpConsultation getConsultation() { return consultation; }
    public void setConsultation(OpConsultation consultation) { this.consultation = consultation; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public OtProcedureMaster getProcedure() { return procedure; }
    public void setProcedure(OtProcedureMaster procedure) { this.procedure = procedure; }

    public String getProcedureCode() { return procedureCode; }
    public void setProcedureCode(String procedureCode) { this.procedureCode = procedureCode; }

    public String getProcedureName() { return procedureName; }
    public void setProcedureName(String procedureName) { this.procedureName = procedureName; }

    public String getSecondaryProcedures() { return secondaryProcedures; }
    public void setSecondaryProcedures(String secondaryProcedures) { this.secondaryProcedures = secondaryProcedures; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getLaterality() { return laterality; }
    public void setLaterality(String laterality) { this.laterality = laterality; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public OtRoom getOtRoom() { return otRoom; }
    public void setOtRoom(OtRoom otRoom) { this.otRoom = otRoom; }

    public String getOtRoomCode() { return otRoomCode; }
    public void setOtRoomCode(String otRoomCode) { this.otRoomCode = otRoomCode; }

    public String getOtRoomName() { return otRoomName; }
    public void setOtRoomName(String otRoomName) { this.otRoomName = otRoomName; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public LocalDateTime getScheduledStart() { return scheduledStart; }
    public void setScheduledStart(LocalDateTime scheduledStart) { this.scheduledStart = scheduledStart; }

    public LocalDateTime getScheduledEnd() { return scheduledEnd; }
    public void setScheduledEnd(LocalDateTime scheduledEnd) { this.scheduledEnd = scheduledEnd; }

    public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }

    public String getPrimarySurgeon() { return primarySurgeon; }
    public void setPrimarySurgeon(String primarySurgeon) { this.primarySurgeon = primarySurgeon; }

    public String getAssistantSurgeon() { return assistantSurgeon; }
    public void setAssistantSurgeon(String assistantSurgeon) { this.assistantSurgeon = assistantSurgeon; }

    public String getAnesthetist() { return anesthetist; }
    public void setAnesthetist(String anesthetist) { this.anesthetist = anesthetist; }

    public String getScrubNurse() { return scrubNurse; }
    public void setScrubNurse(String scrubNurse) { this.scrubNurse = scrubNurse; }

    public String getCirculatingNurse() { return circulatingNurse; }
    public void setCirculatingNurse(String circulatingNurse) { this.circulatingNurse = circulatingNurse; }

    public String getRequiredEquipment() { return requiredEquipment; }
    public void setRequiredEquipment(String requiredEquipment) { this.requiredEquipment = requiredEquipment; }

    public String getBloodRequirementNotes() { return bloodRequirementNotes; }
    public void setBloodRequirementNotes(String bloodRequirementNotes) { this.bloodRequirementNotes = bloodRequirementNotes; }

    public String getPreOpDiagnosis() { return preOpDiagnosis; }
    public void setPreOpDiagnosis(String preOpDiagnosis) { this.preOpDiagnosis = preOpDiagnosis; }

    public String getNpoInstruction() { return npoInstruction; }
    public void setNpoInstruction(String npoInstruction) { this.npoInstruction = npoInstruction; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public String getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(String cancelledBy) { this.cancelledBy = cancelledBy; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public String getBillingMode() { return billingMode; }
    public void setBillingMode(String billingMode) { this.billingMode = billingMode; }

    public String getBillingStatus() { return billingStatus; }
    public void setBillingStatus(String billingStatus) { this.billingStatus = billingStatus; }

    public String getBillRefNo() { return billRefNo; }
    public void setBillRefNo(String billRefNo) { this.billRefNo = billRefNo; }

    public BigDecimal getBilledAmount() { return billedAmount; }
    public void setBilledAmount(BigDecimal billedAmount) { this.billedAmount = billedAmount; }

    public boolean isPostToBilling() { return postToBilling; }
    public void setPostToBilling(boolean postToBilling) { this.postToBilling = postToBilling; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
