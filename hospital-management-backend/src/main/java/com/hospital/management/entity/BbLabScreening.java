package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_lab_tests",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_lab_collection", columnNames = "collection_id")
    },
    indexes = {
        @Index(name = "idx_bb_lab_status", columnList = "finalStatus")
    }
)
public class BbLabScreening extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_lab_collection"))
    private BbBloodCollection collection;

    @Column(nullable = false, length = 48)
    private String sampleBarcode;

    @Column(nullable = false, length = 8)
    private String aboGroup;

    @Column(nullable = false, length = 16)
    private String rhTyping;

    @Column(nullable = false, length = 20)
    private String hivStatus = "NON_REACTIVE";

    @Column(nullable = false, length = 20)
    private String hbsagStatus = "NON_REACTIVE";

    @Column(nullable = false, length = 20)
    private String hcvStatus = "NON_REACTIVE";

    @Column(nullable = false, length = 20)
    private String syphilisStatus = "NON_REACTIVE";

    @Column(nullable = false, length = 20)
    private String malariaStatus = "NON_REACTIVE";

    @Column(length = 80)
    private String testMethod;

    @Column(length = 80)
    private String kitLotNumber;

    @Column(length = 80)
    private String technician;

    @Column(length = 80)
    private String verifiedBy;

    private LocalDateTime testedAt;

    @Column(nullable = false, length = 24)
    private String finalStatus = "QUARANTINE";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BbBloodCollection getCollection() { return collection; }
    public void setCollection(BbBloodCollection collection) { this.collection = collection; }

    public String getSampleBarcode() { return sampleBarcode; }
    public void setSampleBarcode(String sampleBarcode) { this.sampleBarcode = sampleBarcode; }

    public String getAboGroup() { return aboGroup; }
    public void setAboGroup(String aboGroup) { this.aboGroup = aboGroup; }

    public String getRhTyping() { return rhTyping; }
    public void setRhTyping(String rhTyping) { this.rhTyping = rhTyping; }

    public String getHivStatus() { return hivStatus; }
    public void setHivStatus(String hivStatus) { this.hivStatus = hivStatus; }

    public String getHbsagStatus() { return hbsagStatus; }
    public void setHbsagStatus(String hbsagStatus) { this.hbsagStatus = hbsagStatus; }

    public String getHcvStatus() { return hcvStatus; }
    public void setHcvStatus(String hcvStatus) { this.hcvStatus = hcvStatus; }

    public String getSyphilisStatus() { return syphilisStatus; }
    public void setSyphilisStatus(String syphilisStatus) { this.syphilisStatus = syphilisStatus; }

    public String getMalariaStatus() { return malariaStatus; }
    public void setMalariaStatus(String malariaStatus) { this.malariaStatus = malariaStatus; }

    public String getTestMethod() { return testMethod; }
    public void setTestMethod(String testMethod) { this.testMethod = testMethod; }

    public String getKitLotNumber() { return kitLotNumber; }
    public void setKitLotNumber(String kitLotNumber) { this.kitLotNumber = kitLotNumber; }

    public String getTechnician() { return technician; }
    public void setTechnician(String technician) { this.technician = technician; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public LocalDateTime getTestedAt() { return testedAt; }
    public void setTestedAt(LocalDateTime testedAt) { this.testedAt = testedAt; }

    public String getFinalStatus() { return finalStatus; }
    public void setFinalStatus(String finalStatus) { this.finalStatus = finalStatus; }
}
