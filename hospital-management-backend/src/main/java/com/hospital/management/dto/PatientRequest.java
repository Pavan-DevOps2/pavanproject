package com.hospital.management.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PatientRequest(
    String title,
    @NotBlank(message="First name is required") String firstName,
    String middleName,
    @NotBlank(message="Last name is required") String lastName,
    @NotNull(message="Age is required") @Min(0) Integer age,
    @Pattern(regexp="^$|^[YMDymd]$", message="Age unit must be Y, M, or D") String ageUnit,
    @NotBlank(message="Gender is required") String gender,
    LocalDate dateOfBirth,
    @NotBlank(message="Patient type is required") String patientType,
    @NotBlank(message="Specialization is required") String specialization,
    @NotBlank(message="Doctor is required") String doctor,
    @NotBlank(message="Unit is required") String unitName,
    @NotBlank(message="Fee type is required") String feeType,
    @DecimalMin(value="0.00", message="Fee cannot be negative") BigDecimal consultationFee,
    @DecimalMin(value="0.00", message="Discount cannot be negative") BigDecimal charity,
    String caseType,
    @NotBlank(message="Father's name / Husband name is required") String fatherName,
    String motherName,
    @Pattern(regexp="^$|^[6-9][0-9]{9}$", message="Mobile number must be 10 digits starting from 6") String mobileNumber,
    String religion,
    @NotBlank(message="Address is required") String address,
    String area,
    String locality,
    String village,
    String mandal,
    String district,
    String city,
    String state,
    String country,
    @Pattern(regexp="^$|^[0-9]{4,10}$", message="Enter a valid PIN code") String pin,
    String remarks,
    @Pattern(regexp="^$|^[0-9]{12}$", message="Aadhar ID must be 12 digits") String aadharNumber,
    @Pattern(regexp="^$|^[a-zA-Z0-9._@-]{4,32}$", message="Enter a valid ABHA ID") String abhaId,
    String maritalStatus,
    Boolean mlc,
    String mlcNumber
) {}
