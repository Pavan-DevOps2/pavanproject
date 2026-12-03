package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserUpsertRequest(
    String employeeCode,
    @NotBlank(message = "Username is required")
    String username,
    String password,
    @NotBlank(message = "Full name is required")
    String fullName,
    String email,
    String mobileNumber,
    String designation,
    String department,
    @NotNull(message = "Role is required")
    Long roleId,
    Boolean active,
    Boolean locked,
    Boolean mustChangePassword
) {}
