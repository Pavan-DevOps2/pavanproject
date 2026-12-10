package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record IpChargeRequest(
    @NotNull(message = "IP Admission ID is required")
    Long ipAdmissionId,

    Long serviceId,

    @NotBlank(message = "Description is required")
    String description,

    String itemCode,
    String categoryName,

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    Integer quantity,

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Unit price cannot be negative")
    BigDecimal unitPrice,

    @DecimalMin(value = "0.0", inclusive = true, message = "Discount cannot be negative")
    BigDecimal discountAmount,

    String sourceType,
    Long labTestId,
    String priority,
    Long labOrderId,
    Long radiologyOrderId
) {
    public IpChargeRequest(
        Long ipAdmissionId,
        Long serviceId,
        String description,
        String itemCode,
        String categoryName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal discountAmount,
        String sourceType,
        Long labTestId,
        String priority
    ) {
        this(ipAdmissionId, serviceId, description, itemCode, categoryName, quantity, unitPrice, discountAmount, sourceType, labTestId, priority, null, null);
    }
}
