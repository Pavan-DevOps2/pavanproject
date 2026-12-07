package com.hospital.management.dto;

import java.time.LocalDateTime;

public record PharmacySupplierResponse(
    Long id,
    String supplierCode,
    String name,
    String contactPerson,
    String phone,
    String email,
    String gstin,
    String drugLicenseNo,
    String address,
    String paymentTerms,
    boolean active,
    LocalDateTime updatedAt
) {}
