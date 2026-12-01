package com.hospital.management.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientRequest(
    String title,
    @NotBlank(message="First name is required") String firstName,
    String middleName,
    @NotBlank(message="Last name is required") String lastName,
    @NotNull(message="Age is required") @Min(0) @Max(125) Integer age,
    String gender,
    LocalDate dateOfBirth,
    @NotBlank(message="Patient type is required") String patientType,
    @NotBlank(message="Specialization is required") String specialization,
    @NotBlank(message="Doctor is required") String doctor,
    @NotBlank(message="Unit is required") String unitName,
    String feeType,
    String caseType,
    String fatherName,
    String motherName,
    @Pattern(regexp="^$|^[0-9+() -]{7,20}$", message="Enter a valid mobile number") String mobileNumber,
    String religion,
    @NotBlank(message="Address is required") String address,
    String area,
    String city,
    String state,
    String country,
    String remarks
) {}
