package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "patients",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_patient_pmrn", columnNames = "pmrn"),
        @UniqueConstraint(name = "uk_patient_opid", columnNames = "opid")
    },
    indexes = {
        @Index(name = "idx_patient_reg_date", columnList = "registrationDate"),
        @Index(name = "idx_patient_mobile", columnList = "mobileNumber"),
        @Index(name = "idx_patient_name", columnList = "firstName, lastName"),
        @Index(name = "idx_patient_first_name", columnList = "firstName"),
        @Index(name = "idx_patient_last_name", columnList = "lastName"),
        @Index(name = "idx_patient_created", columnList = "createdAt, id")
    }
)
public class Patient {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version = 0L;
    @Column(nullable=false, unique=true, length=32) private String pmrn;
    @Column(nullable=false, unique=true, length=32) private String opid;
    private LocalDate registrationDate;
    private String title;
    @Column(nullable=false) private String firstName;
    private String middleName;
    @Column(nullable=false) private String lastName;
    @Column(nullable=false) private Integer age;
    @Column(length=4) private String ageUnit;
    private String gender;
    private LocalDate dateOfBirth;
    @Column(nullable=false) private String patientType;
    @Column(nullable=false) private String specialization;
    @Column(nullable=false) private String doctor;
    @Column(nullable=false) private String unitName;
    private String feeType;
    @Column(precision = 10, scale = 2) private BigDecimal consultationFee;
    @Column(precision = 10, scale = 2) private BigDecimal charity;
    @Column(precision = 10, scale = 2) private BigDecimal netAmount;
    private String caseType;
    private String fatherName;
    private String motherName;
    private String mobileNumber;
    private String religion;
    @Column(nullable=false, length=1000) private String address;
    private String area;
    private String city;
    private String state;
    private String country;
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "address_id")
    private Address addressRecord;
    @Column(length=2000) private String remarks;
    @Column(length=20) private String aadharNumber;
    @Column(length=32) private String abhaId;
    @Column(length=30) private String maritalStatus;
    private Boolean mlc = false;
    @Column(length=80) private String mlcNumber;
    @Column(length=500) private String drugAllergies;
    @Column(length=500) private String foodAllergies;
    @Column(length=16) private String dataSource;
    private LocalDateTime createdAt;
    @Column(length = 80) private String createdBy;
    @Column(length = 80) private String updatedBy;

    @OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
    @OrderBy("createdAt DESC, id DESC")
    private List<OpConsultation> consultations = new ArrayList<>();

    @PrePersist
    void beforeInsert() {
        if (registrationDate == null) registrationDate = LocalDate.now();
        if (ageUnit == null || ageUnit.isBlank()) ageUnit = "Y";
        if (dataSource == null) dataSource = "ACTUAL";
        if (createdAt == null) createdAt = LocalDateTime.now();
        String actor = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
        if (createdBy == null || createdBy.isBlank()) createdBy = actor;
        if (updatedBy == null || updatedBy.isBlank()) updatedBy = createdBy;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedBy = com.hospital.management.security.SecurityUtils.currentUsernameOrSystem();
    }

    public Long getId(){return id;} public void setId(Long v){id=v;}
    public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
    public String getPmrn(){return pmrn;} public void setPmrn(String v){pmrn=v;}
    public String getOpid(){return opid;} public void setOpid(String v){opid=v;}
    public LocalDate getRegistrationDate(){return registrationDate;} public void setRegistrationDate(LocalDate v){registrationDate=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getFirstName(){return firstName;} public void setFirstName(String v){firstName=v;}
    public String getMiddleName(){return middleName;} public void setMiddleName(String v){middleName=v;}
    public String getLastName(){return lastName;} public void setLastName(String v){lastName=v;}
    public Integer getAge(){return age;} public void setAge(Integer v){age=v;}
    public String getAgeUnit(){return ageUnit;} public void setAgeUnit(String v){ageUnit=v;}
    public String getGender(){return gender;} public void setGender(String v){gender=v;}
    public LocalDate getDateOfBirth(){return dateOfBirth;} public void setDateOfBirth(LocalDate v){dateOfBirth=v;}
    public String getPatientType(){return patientType;} public void setPatientType(String v){patientType=v;}
    public String getSpecialization(){return specialization;} public void setSpecialization(String v){specialization=v;}
    public String getDoctor(){return doctor;} public void setDoctor(String v){doctor=v;}
    public String getUnitName(){return unitName;} public void setUnitName(String v){unitName=v;}
    public String getFeeType(){return feeType;} public void setFeeType(String v){feeType=v;}
    public BigDecimal getConsultationFee(){return consultationFee;} public void setConsultationFee(BigDecimal v){consultationFee=v;}
    public BigDecimal getCharity(){return charity;} public void setCharity(BigDecimal v){charity=v;}
    public BigDecimal getNetAmount(){return netAmount;} public void setNetAmount(BigDecimal v){netAmount=v;}
    public String getCaseType(){return caseType;} public void setCaseType(String v){caseType=v;}
    public String getFatherName(){return fatherName;} public void setFatherName(String v){fatherName=v;}
    public String getMotherName(){return motherName;} public void setMotherName(String v){motherName=v;}
    public String getMobileNumber(){return mobileNumber;} public void setMobileNumber(String v){mobileNumber=v;}
    public String getReligion(){return religion;} public void setReligion(String v){religion=v;}
    public String getAddress(){return address;} public void setAddress(String v){address=v;}
    public String getArea(){return area;} public void setArea(String v){area=v;}
    public String getCity(){return city;} public void setCity(String v){city=v;}
    public String getState(){return state;} public void setState(String v){state=v;}
    public String getCountry(){return country;} public void setCountry(String v){country=v;}
    public Address getAddressRecord(){return addressRecord;} public void setAddressRecord(Address v){addressRecord=v;}
    public String getRemarks(){return remarks;} public void setRemarks(String v){remarks=v;}
    public String getAadharNumber(){return aadharNumber;} public void setAadharNumber(String v){aadharNumber=v;}
    public String getAbhaId(){return abhaId;} public void setAbhaId(String v){abhaId=v;}
    public String getMaritalStatus(){return maritalStatus;} public void setMaritalStatus(String v){maritalStatus=v;}
    public Boolean getMlc(){return mlc;} public void setMlc(Boolean v){mlc=v;}
    public String getMlcNumber(){return mlcNumber;} public void setMlcNumber(String v){mlcNumber=v;}
    public String getDrugAllergies(){return drugAllergies;} public void setDrugAllergies(String v){drugAllergies=v;}
    public String getFoodAllergies(){return foodAllergies;} public void setFoodAllergies(String v){foodAllergies=v;}
    public String getDataSource(){return dataSource;} public void setDataSource(String v){dataSource=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
    public List<OpConsultation> getConsultations(){return consultations;} public void setConsultations(List<OpConsultation> v){consultations=v;}
}
