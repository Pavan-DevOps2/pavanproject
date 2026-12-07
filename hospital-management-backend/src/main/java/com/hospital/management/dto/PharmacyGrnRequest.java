package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PharmacyGrnRequest(
    Long supplierId,
    @Size(max = 48) String invoiceNo,
    LocalDate receivedDate,
    @Size(max = 300) String remarks,
    @NotEmpty @Valid List<Item> items
) {
    public record Item(
        @NotNull Long medicineId,
        @NotBlank @Size(max = 64) String batchNo,
        @NotNull LocalDate expiryDate,
        @NotNull @Min(1) Integer quantity,
        @DecimalMin("0.00") BigDecimal purchaseRate,
        @DecimalMin("0.00") BigDecimal mrp,
        @DecimalMin("0.00") BigDecimal saleRate,
        @DecimalMin("0.00") BigDecimal gstPercent
    ) {}
}
