package com.hospital.management.dto;

import jakarta.validation.constraints.Pattern;

public record AddressRequest(
    String addressLine,
    String locality,
    String village,
    String mandal,
    String district,
    String state,
    String country,
    @Pattern(regexp = "^$|^[0-9]{4,10}$", message = "Enter a valid PIN code")
    String pin,
    @Pattern(regexp = "^$|^[0-9+() -]{7,20}$", message = "Enter a valid mobile number")
    String mobileNumber,
    Boolean active
) {}
