package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PharmacyIpSettleRequest(
    @NotBlank @Size(max = 32) String ipid,
    boolean useAvailableAdvance,
    @DecimalMin("0.00") BigDecimal cashAmount,
    @Size(max = 24) String paymentMode,
    @Size(max = 300) String remarks
) {}
