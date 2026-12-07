package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "pharmacy_supplier",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_phm_supplier_code", columnNames = "supplierCode")
    },
    indexes = {
        @Index(name = "idx_phm_supplier_name", columnList = "name"),
        @Index(name = "idx_phm_supplier_active", columnList = "active")
    }
)
public class PharmacySupplier extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String supplierCode;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(length = 100)
    private String contactPerson;

    @Column(length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(length = 32)
    private String gstin;

    @Column(length = 64)
    private String drugLicenseNo;

    @Column(length = 400)
    private String address;

    @Column(length = 60)
    private String paymentTerms;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSupplierCode() { return supplierCode; }
    public void setSupplierCode(String supplierCode) { this.supplierCode = supplierCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public String getDrugLicenseNo() { return drugLicenseNo; }
    public void setDrugLicenseNo(String drugLicenseNo) { this.drugLicenseNo = drugLicenseNo; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPaymentTerms() { return paymentTerms; }
    public void setPaymentTerms(String paymentTerms) { this.paymentTerms = paymentTerms; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
