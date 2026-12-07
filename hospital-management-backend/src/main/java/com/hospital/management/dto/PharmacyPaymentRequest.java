package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PharmacyPaymentRequest(
    @NotNull @DecimalMin("0.01") BigDecimal amount,
    @Size(max = 24) String paymentMode,
    @Size(max = 300) String remarks
) {}
