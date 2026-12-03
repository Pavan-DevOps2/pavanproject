package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "lab_order",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_lab_order_no", columnNames = "labOrderNo")
    },
    indexes = {
        @Index(name = "idx_lab_order_encounter", columnList = "encounterType, status"),
        @Index(name = "idx_lab_order_pmrn", columnList = "pmrn"),
        @Index(name = "idx_lab_order_opid", columnList = "opid"),
        @Index(name = "idx_lab_order_ipid", columnList = "ipid"),
        @Index(name = "idx_lab_order_date", columnList = "orderDateTime")
    }
)
public class LabOrder extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String labOrderNo;

    @Column(nullable = false, length = 8)
    private String encounterType; // OP or IP

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_order_patient"))
    private Patient patient;

    @Column(nullable = false, length = 32)
    private String pmrn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consultation_id", foreignKey = @ForeignKey(name = "fk_lab_order_consult"))
    private OpConsultation consultation;

    @Column(length = 32)
    private String opid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ip_admission_id", foreignKey = @ForeignKey(name = "fk_lab_order_admission"))
    private IpAdmission ipAdmission;

    @Column(length = 32)
    private String ipid;

    @Column(length = 80)
    private String wardName;

    @Column(length = 32)
    private String bedNumber;

    @Column(length = 120)
    private String orderingDoctor;

    @Column(nullable = false)
    private LocalDateTime orderDateTime;

    @Column(nullable = false, length = 16)
    private String priority = "ROUTINE"; // ROUTINE | STAT

    @Column(nullable = false, length = 16)
    private String billingStatus = "UNBILLED"; // UNBILLED | BILLED | FREE

    @Column(length = 32)
    private String billRefNo;

    @Column(nullable = false, length = 24)
    private String status = "ORDERED"; // ORDERED | SAMPLE_COLLECTED | IN_PROGRESS | VERIFIED

    @Column(length = 400)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLabOrderNo() { return labOrderNo; }
    public void setLabOrderNo(String labOrderNo) { this.labOrderNo = labOrderNo; }

    public String getEncounterType() { return encounterType; }
    public void setEncounterType(String encounterType) { this.encounterType = encounterType; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public OpConsultation getConsultation() { return consultation; }
    public void setConsultation(OpConsultation consultation) { this.consultation = consultation; }

    public String getOpid() { return opid; }
    public void setOpid(String opid) { this.opid = opid; }

    public IpAdmission getIpAdmission() { return ipAdmission; }
    public void setIpAdmission(IpAdmission ipAdmission) { this.ipAdmission = ipAdmission; }

    public String getIpid() { return ipid; }
    public void setIpid(String ipid) { this.ipid = ipid; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getOrderingDoctor() { return orderingDoctor; }
    public void setOrderingDoctor(String orderingDoctor) { this.orderingDoctor = orderingDoctor; }

    public LocalDateTime getOrderDateTime() { return orderDateTime; }
    public void setOrderDateTime(LocalDateTime orderDateTime) { this.orderDateTime = orderDateTime; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getBillingStatus() { return billingStatus; }
    public void setBillingStatus(String billingStatus) { this.billingStatus = billingStatus; }

    public String getBillRefNo() { return billRefNo; }
    public void setBillRefNo(String billRefNo) { this.billRefNo = billRefNo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
