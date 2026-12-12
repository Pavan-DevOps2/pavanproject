package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "ot_operative_note",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_ot_opnote_case", columnNames = "surgery_case_id")
    }
)
public class OtOperativeNote extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgery_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ot_opnote_case"))
    private OtSurgeryCase surgeryCase;

    @Column(length = 500)
    private String preOpDiagnosis;

    @Column(length = 500)
    private String postOpDiagnosis;

    @Column(length = 300)
    private String procedurePerformed;

    @Column(length = 120)
    private String surgeonName;

    @Column(length = 120)
    private String assistantName;

    @Column(length = 120)
    private String scrubNurseName;

    @Column(length = 120)
    private String circulatingNurseName;

    @Column(length = 200)
    private String incisionType;

    @Column(length = 2000)
    private String intraOpFindings;

    @Column(length = 3000)
    private String operativeSteps;

    @Column(length = 600)
    private String closureDetails;

    @Column(length = 400)
    private String drainsPlaced;

    @Column(length = 400)
    private String specimensSent;

    @Column(length = 40)
    private String histopathLabOrderNo;

    @Column(length = 600)
    private String intraOpComplications;

    @Column(length = 2000)
    private String postOpInstructions;

    @Column(length = 120)
    private String surgeonSignedBy;

    private LocalDateTime surgeonSignedAt;

    // PACU / Recovery Room
    private LocalDateTime pacuArrivedAt;

    @Column(length = 32)
    private String pacuBed;

    private Integer pacuActivityScore = 2;
    @Column(length = 200)
    private String pacuActivityOther;
    private Integer pacuRespirationScore = 2;
    @Column(length = 200)
    private String pacuRespirationOther;
    private Integer pacuCirculationScore = 2;
    private Integer pacuConsciousnessScore = 2;
    @Column(length = 200)
    private String pacuConsciousnessOther;
    private Integer pacuSpo2Score = 2;
    private Integer pacuAldreteTotal = 10;
    private Integer pacuPainVas = 0;

    @Column(length = 600)
    private String pacuVitalsNotes;

    @Column(nullable = false)
    private boolean pacuPonv = false;

    @Column(length = 32)
    private String pacuDischargeStatus = "PENDING"; // PENDING | IN_PACU | CLEARED_TO_WARD | TRANSFERRED_ICU

    @Column(length = 120)
    private String pacuDischargedBy;

    private LocalDateTime pacuDischargedAt;

    @Column(nullable = false)
    private boolean postOpOrdersPushed = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OtSurgeryCase getSurgeryCase() { return surgeryCase; }
    public void setSurgeryCase(OtSurgeryCase surgeryCase) { this.surgeryCase = surgeryCase; }

    public String getPreOpDiagnosis() { return preOpDiagnosis; }
    public void setPreOpDiagnosis(String preOpDiagnosis) { this.preOpDiagnosis = preOpDiagnosis; }

    public String getPostOpDiagnosis() { return postOpDiagnosis; }
    public void setPostOpDiagnosis(String postOpDiagnosis) { this.postOpDiagnosis = postOpDiagnosis; }

    public String getProcedurePerformed() { return procedurePerformed; }
    public void setProcedurePerformed(String procedurePerformed) { this.procedurePerformed = procedurePerformed; }

    public String getSurgeonName() { return surgeonName; }
    public void setSurgeonName(String surgeonName) { this.surgeonName = surgeonName; }

    public String getAssistantName() { return assistantName; }
    public void setAssistantName(String assistantName) { this.assistantName = assistantName; }

    public String getScrubNurseName() { return scrubNurseName; }
    public void setScrubNurseName(String scrubNurseName) { this.scrubNurseName = scrubNurseName; }

    public String getCirculatingNurseName() { return circulatingNurseName; }
    public void setCirculatingNurseName(String circulatingNurseName) { this.circulatingNurseName = circulatingNurseName; }

    public String getIncisionType() { return incisionType; }
    public void setIncisionType(String incisionType) { this.incisionType = incisionType; }

    public String getIntraOpFindings() { return intraOpFindings; }
    public void setIntraOpFindings(String intraOpFindings) { this.intraOpFindings = intraOpFindings; }

    public String getOperativeSteps() { return operativeSteps; }
    public void setOperativeSteps(String operativeSteps) { this.operativeSteps = operativeSteps; }

    public String getClosureDetails() { return closureDetails; }
    public void setClosureDetails(String closureDetails) { this.closureDetails = closureDetails; }

    public String getDrainsPlaced() { return drainsPlaced; }
    public void setDrainsPlaced(String drainsPlaced) { this.drainsPlaced = drainsPlaced; }

    public String getSpecimensSent() { return specimensSent; }
    public void setSpecimensSent(String specimensSent) { this.specimensSent = specimensSent; }

    public String getHistopathLabOrderNo() { return histopathLabOrderNo; }
    public void setHistopathLabOrderNo(String histopathLabOrderNo) { this.histopathLabOrderNo = histopathLabOrderNo; }

    public String getIntraOpComplications() { return intraOpComplications; }
    public void setIntraOpComplications(String intraOpComplications) { this.intraOpComplications = intraOpComplications; }

    public String getPostOpInstructions() { return postOpInstructions; }
    public void setPostOpInstructions(String postOpInstructions) { this.postOpInstructions = postOpInstructions; }

    public String getSurgeonSignedBy() { return surgeonSignedBy; }
    public void setSurgeonSignedBy(String surgeonSignedBy) { this.surgeonSignedBy = surgeonSignedBy; }

    public LocalDateTime getSurgeonSignedAt() { return surgeonSignedAt; }
    public void setSurgeonSignedAt(LocalDateTime surgeonSignedAt) { this.surgeonSignedAt = surgeonSignedAt; }

    public LocalDateTime getPacuArrivedAt() { return pacuArrivedAt; }
    public void setPacuArrivedAt(LocalDateTime pacuArrivedAt) { this.pacuArrivedAt = pacuArrivedAt; }

    public String getPacuBed() { return pacuBed; }
    public void setPacuBed(String pacuBed) { this.pacuBed = pacuBed; }

    public Integer getPacuActivityScore() { return pacuActivityScore; }
    public void setPacuActivityScore(Integer pacuActivityScore) { this.pacuActivityScore = pacuActivityScore; }

    public String getPacuActivityOther() { return pacuActivityOther; }
    public void setPacuActivityOther(String pacuActivityOther) { this.pacuActivityOther = pacuActivityOther; }

    public Integer getPacuRespirationScore() { return pacuRespirationScore; }
    public void setPacuRespirationScore(Integer pacuRespirationScore) { this.pacuRespirationScore = pacuRespirationScore; }

    public String getPacuRespirationOther() { return pacuRespirationOther; }
    public void setPacuRespirationOther(String pacuRespirationOther) { this.pacuRespirationOther = pacuRespirationOther; }

    public Integer getPacuCirculationScore() { return pacuCirculationScore; }
    public void setPacuCirculationScore(Integer pacuCirculationScore) { this.pacuCirculationScore = pacuCirculationScore; }

    public Integer getPacuConsciousnessScore() { return pacuConsciousnessScore; }
    public void setPacuConsciousnessScore(Integer pacuConsciousnessScore) { this.pacuConsciousnessScore = pacuConsciousnessScore; }

    public String getPacuConsciousnessOther() { return pacuConsciousnessOther; }
    public void setPacuConsciousnessOther(String pacuConsciousnessOther) { this.pacuConsciousnessOther = pacuConsciousnessOther; }

    public Integer getPacuSpo2Score() { return pacuSpo2Score; }
    public void setPacuSpo2Score(Integer pacuSpo2Score) { this.pacuSpo2Score = pacuSpo2Score; }

    public Integer getPacuAldreteTotal() { return pacuAldreteTotal; }
    public void setPacuAldreteTotal(Integer pacuAldreteTotal) { this.pacuAldreteTotal = pacuAldreteTotal; }

    public Integer getPacuPainVas() { return pacuPainVas; }
    public void setPacuPainVas(Integer pacuPainVas) { this.pacuPainVas = pacuPainVas; }

    public String getPacuVitalsNotes() { return pacuVitalsNotes; }
    public void setPacuVitalsNotes(String pacuVitalsNotes) { this.pacuVitalsNotes = pacuVitalsNotes; }

    public boolean isPacuPonv() { return pacuPonv; }
    public void setPacuPonv(boolean pacuPonv) { this.pacuPonv = pacuPonv; }

    public String getPacuDischargeStatus() { return pacuDischargeStatus; }
    public void setPacuDischargeStatus(String pacuDischargeStatus) { this.pacuDischargeStatus = pacuDischargeStatus; }

    public String getPacuDischargedBy() { return pacuDischargedBy; }
    public void setPacuDischargedBy(String pacuDischargedBy) { this.pacuDischargedBy = pacuDischargedBy; }

    public LocalDateTime getPacuDischargedAt() { return pacuDischargedAt; }
    public void setPacuDischargedAt(LocalDateTime pacuDischargedAt) { this.pacuDischargedAt = pacuDischargedAt; }

    public boolean isPostOpOrdersPushed() { return postOpOrdersPushed; }
    public void setPostOpOrdersPushed(boolean postOpOrdersPushed) { this.postOpOrdersPushed = postOpOrdersPushed; }
}
