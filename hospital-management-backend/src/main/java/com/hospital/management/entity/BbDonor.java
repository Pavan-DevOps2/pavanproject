package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "bb_donors",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bb_donor_code", columnNames = "donorCode")
    },
    indexes = {
        @Index(name = "idx_bb_donor_group", columnList = "bloodGroup"),
        @Index(name = "idx_bb_donor_mobile", columnList = "mobileNumber"),
        @Index(name = "idx_bb_donor_deferral", columnList = "deferralStatus")
    }
)
public class BbDonor extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String donorCode;

    @Column(nullable = false, length = 140)
    private String fullName;

    private LocalDate dob;
    private Integer age;

    @Column(nullable = false, length = 16)
    private String gender;

    @Column(nullable = false, length = 20)
    private String mobileNumber;

    @Column(length = 400)
    private String address;

    @Column(nullable = false, length = 8)
    private String bloodGroup;

    @Column(length = 40)
    private String idProofType;

    @Column(length = 64)
    private String idProofNumber;

    @Column(nullable = false, length = 24)
    private String donorType = "VOLUNTARY";

    private boolean previousDonation = false;
    private LocalDate lastDonationDate;

    @Column(precision = 5, scale = 1)
    private BigDecimal weightKg;

    @Column(precision = 4, scale = 1)
    private BigDecimal hemoglobinGdl;

    private Integer bpSystolic;
    private Integer bpDiastolic;
    private Integer pulseBpm;

    @Column(nullable = false, length = 24)
    private String deferralStatus = "ELIGIBLE";

    @Column(length = 300)
    private String deferralReason;

    private LocalDate deferralUntilDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDonorCode() { return donorCode; }
    public void setDonorCode(String donorCode) { this.donorCode = donorCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public LocalDate getDob() { return dob; }
    public void setDob(LocalDate dob) { this.dob = dob; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getIdProofType() { return idProofType; }
    public void setIdProofType(String idProofType) { this.idProofType = idProofType; }

    public String getIdProofNumber() { return idProofNumber; }
    public void setIdProofNumber(String idProofNumber) { this.idProofNumber = idProofNumber; }

    public String getDonorType() { return donorType; }
    public void setDonorType(String donorType) { this.donorType = donorType; }

    public boolean isPreviousDonation() { return previousDonation; }
    public void setPreviousDonation(boolean previousDonation) { this.previousDonation = previousDonation; }

    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(LocalDate lastDonationDate) { this.lastDonationDate = lastDonationDate; }

    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

    public BigDecimal getHemoglobinGdl() { return hemoglobinGdl; }
    public void setHemoglobinGdl(BigDecimal hemoglobinGdl) { this.hemoglobinGdl = hemoglobinGdl; }

    public Integer getBpSystolic() { return bpSystolic; }
    public void setBpSystolic(Integer bpSystolic) { this.bpSystolic = bpSystolic; }

    public Integer getBpDiastolic() { return bpDiastolic; }
    public void setBpDiastolic(Integer bpDiastolic) { this.bpDiastolic = bpDiastolic; }

    public Integer getPulseBpm() { return pulseBpm; }
    public void setPulseBpm(Integer pulseBpm) { this.pulseBpm = pulseBpm; }

    public String getDeferralStatus() { return deferralStatus; }
    public void setDeferralStatus(String deferralStatus) { this.deferralStatus = deferralStatus; }

    public String getDeferralReason() { return deferralReason; }
    public void setDeferralReason(String deferralReason) { this.deferralReason = deferralReason; }

    public LocalDate getDeferralUntilDate() { return deferralUntilDate; }
    public void setDeferralUntilDate(LocalDate deferralUntilDate) { this.deferralUntilDate = deferralUntilDate; }
}
