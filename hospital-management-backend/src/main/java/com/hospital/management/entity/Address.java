package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "address")
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 32)
    private String pmrn;

    @Column(length = 1000)
    private String addressLine;

    @Column(length = 120)
    private String locality;

    @Column(length = 120)
    private String village;

    @Column(length = 120)
    private String mandal;

    @Column(length = 120)
    private String district;

    @Column(length = 120)
    private String state;

    @Column(length = 120)
    private String country;

    @Column(length = 16)
    private String pin;

    @Column(length = 24)
    private String mobileNumber;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPmrn() { return pmrn; }
    public void setPmrn(String pmrn) { this.pmrn = pmrn; }

    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }

    public String getMandal() { return mandal; }
    public void setMandal(String mandal) { this.mandal = mandal; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPin() { return pin; }
    public void setPin(String pin) { this.pin = pin; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
