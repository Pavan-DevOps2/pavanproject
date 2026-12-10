package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record OpBillRequest(
    @NotNull(message = "Patient ID is required")
    Long patientId,

    String opid,

    @DecimalMin(value = "0.0", inclusive = true, message = "Discount cannot be negative")
    BigDecimal discountAmount,

    @DecimalMin(value = "0.0", inclusive = true, message = "Charity cannot be negative")
    BigDecimal charityAmount,

    @DecimalMin(value = "0.0", inclusive = true, message = "Paid amount cannot be negative")
    BigDecimal paidAmount,

    @NotBlank(message = "Payment mode is required")
    String paymentMode,

    String referenceNo,
    String remarks,

    @NotEmpty(message = "At least one bill item is required")
    @Valid
    List<OpBillItemRequest> items
) {
    public record OpBillItemRequest(
        Long serviceId,

        @NotBlank(message = "Item name is required")
        String itemName,

        String itemCode,
        String categoryName,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        Integer quantity,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Unit price cannot be negative")
        BigDecimal unitPrice,

        @DecimalMin(value = "0.0", inclusive = true, message = "Line discount cannot be negative")
        BigDecimal discountAmount,

        Long labTestId,
        Long labOrderId,
        Long radiologyOrderId
    ) {
        public OpBillItemRequest(
            Long serviceId,
            String itemName,
            String itemCode,
            String categoryName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal discountAmount,
            Long labTestId
        ) {
            this(serviceId, itemName, itemCode, categoryName, quantity, unitPrice, discountAmount, labTestId, null, null);
        }
    }
}
