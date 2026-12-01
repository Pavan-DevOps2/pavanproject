package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;

public record IpTransferRequest(
    @NotBlank(message = "IPID is required") String ipid,
    @NotBlank(message = "Requested Bed is required") String requestedBedType,
    @NotBlank(message = "Allotted Bed is required") String allottedBedType,
    @NotBlank(message = "Tariff to Bill is required") String tariffToBill,
    @NotBlank(message = "Select Ward is required") String toWardName,
    @NotBlank(message = "Bed Number is required") String toBedNumber
) {}
