package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "bb_collections",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_col_code", columnNames = "donationCode"),
        @UniqueConstraint(name = "uk_bb_col_bag", columnNames = "collectionBagNumber")
    },
    indexes = {
        @Index(name = "idx_bb_col_donor", columnList = "donor_id"),
        @Index(name = "idx_bb_col_dt", columnList = "collectionDateTime")
    }
)
public class BbBloodCollection extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String donationCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bb_col_donor"))
    private BbDonor donor;

    @Column(nullable = false, length = 8)
    private String bloodGroup;

    @Column(nullable = false, length = 24)
    private String donationType = "WHOLE_BLOOD";

    @Column(nullable = false)
    private LocalDateTime collectionDateTime;

    @Column(nullable = false, unique = true, length = 48)
    private String collectionBagNumber;

    @Column(nullable = false, length = 24)
    private String bagType = "TRIPLE";

    private Integer collectionVolumeMl = 350;

    @Column(length = 120)
    private String phlebotomist;

    @Column(length = 120)
    private String collectionSite;

    @Column(length = 300)
    private String adverseReaction = "None";

    @Column(nullable = false, length = 24)
    private String collectionStatus = "COMPLETED";

    @Column(nullable = false, length = 24)
    private String labStatus = "PENDING";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDonationCode() { return donationCode; }
    public void setDonationCode(String donationCode) { this.donationCode = donationCode; }

    public BbDonor getDonor() { return donor; }
    public void setDonor(BbDonor donor) { this.donor = donor; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getDonationType() { return donationType; }
    public void setDonationType(String donationType) { this.donationType = donationType; }

    public LocalDateTime getCollectionDateTime() { return collectionDateTime; }
    public void setCollectionDateTime(LocalDateTime collectionDateTime) { this.collectionDateTime = collectionDateTime; }

    public String getCollectionBagNumber() { return collectionBagNumber; }
    public void setCollectionBagNumber(String collectionBagNumber) { this.collectionBagNumber = collectionBagNumber; }

    public String getBagType() { return bagType; }
    public void setBagType(String bagType) { this.bagType = bagType; }

    public Integer getCollectionVolumeMl() { return collectionVolumeMl; }
    public void setCollectionVolumeMl(Integer collectionVolumeMl) { this.collectionVolumeMl = collectionVolumeMl; }

    public String getPhlebotomist() { return phlebotomist; }
    public void setPhlebotomist(String phlebotomist) { this.phlebotomist = phlebotomist; }

    public String getCollectionSite() { return collectionSite; }
    public void setCollectionSite(String collectionSite) { this.collectionSite = collectionSite; }

    public String getAdverseReaction() { return adverseReaction; }
    public void setAdverseReaction(String adverseReaction) { this.adverseReaction = adverseReaction; }

    public String getCollectionStatus() { return collectionStatus; }
    public void setCollectionStatus(String collectionStatus) { this.collectionStatus = collectionStatus; }

    public String getLabStatus() { return labStatus; }
    public void setLabStatus(String labStatus) { this.labStatus = labStatus; }
}
