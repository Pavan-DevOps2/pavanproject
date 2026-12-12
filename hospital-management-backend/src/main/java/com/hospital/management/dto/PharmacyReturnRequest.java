package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PharmacyReturnRequest(
    @NotBlank(message = "Return reason is required") @Size(max = 300) String remarks,
    @NotEmpty @Valid List<Item> items
) {
    public record Item(
        @NotNull Long saleItemId,
        @NotNull @Min(1) Integer returnQty
    ) {}
}
