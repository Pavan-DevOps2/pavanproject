package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PharmacySupplierRequest(
    @NotBlank @Size(max = 32) String supplierCode,
    @NotBlank @Size(max = 140) String name,
    @Size(max = 100) String contactPerson,
    @Size(max = 20) String phone,
    @Size(max = 120) String email,
    @Size(max = 32) String gstin,
    @Size(max = 64) String drugLicenseNo,
    @Size(max = 400) String address,
    @Size(max = 60) String paymentTerms
) {}
