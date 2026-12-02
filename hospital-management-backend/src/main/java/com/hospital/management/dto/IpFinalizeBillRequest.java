package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record IpFinalizeBillRequest(
    @NotNull(message = "IP Admission ID is required")
    Long ipAdmissionId,

    @DecimalMin(value = "0.0", inclusive = true, message = "Discount cannot be negative")
    BigDecimal discountAmount,

    @DecimalMin(value = "0.0", inclusive = true, message = "Charity cannot be negative")
    BigDecimal charityAmount,

    @DecimalMin(value = "0.0", inclusive = true, message = "Balance paid cannot be negative")
    BigDecimal balancePaid,

    String paymentMode,
    String referenceNo,
    String remarks
) {}
