package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "op_prescription_items",
    indexes = {
        @Index(name = "idx_op_rx_consult", columnList = "clinical_consultation_id")
    }
)
public class OpPrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinical_consultation_id", nullable = false, foreignKey = @ForeignKey(name = "fk_op_rx_clinical"))
    private OpClinicalConsultation clinicalConsultation;

    private Long medicineId;

    @Column(nullable = false, length = 180)
    private String drugName;

    @Column(length = 80)
    private String dose;

    @Column(length = 40)
    private String route = "ORAL";

    @Column(length = 40)
    private String frequency = "BD";

    private Integer durationDays;

    private Integer quantity;

    @Column(length = 400)
    private String instructions;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OpClinicalConsultation getClinicalConsultation() { return clinicalConsultation; }
    public void setClinicalConsultation(OpClinicalConsultation clinicalConsultation) { this.clinicalConsultation = clinicalConsultation; }

    public Long getMedicineId() { return medicineId; }
    public void setMedicineId(Long medicineId) { this.medicineId = medicineId; }

    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }

    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }

    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
}
