package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PharmacyIpAdvanceRequest(
    @NotBlank @Size(max = 32) String ipid,
    @NotNull @DecimalMin("0.01") BigDecimal amount,
    @NotBlank @Size(max = 24) String paymentMode,
    @Size(max = 24) String entryType,
    @Size(max = 80) String referenceNo,
    @Size(max = 300) String remarks
) {}
