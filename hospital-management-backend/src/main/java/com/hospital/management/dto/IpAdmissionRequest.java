package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record IpAdmissionRequest(
    @NotBlank(message = "OPID is required") String opid,
    @NotBlank(message = "PMRN is required") String pmrn,
    LocalDateTime admitDateTime,
    String unitName,
    @NotBlank(message = "Specialization is required") String specialization,
    String subDepartment,
    @NotBlank(message = "Doctor is required") String doctor,
    @NotBlank(message = "Patient type is required") String patientType,
    @NotBlank(message = "Admission type is required") String admissionType,
    String feeType,
    @NotBlank(message = "Bed type is required") String bedType,
    @NotBlank(message = "Select Ward is required") String wardName,
    @NotBlank(message = "Bed Number is required") String bedNumber,
    String husbandName,
    String fatherName,
    String nextOfKin,
    String nationality,
    String heightCm,
    String weightKg,
    String maritalStatus,
    String mobileNumber,
    String emergencyContact,
    String address,
    String area,
    String city,
    String state,
    String country,
    String remarks
) {}
