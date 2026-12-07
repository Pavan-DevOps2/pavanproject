package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(
    @NotNull Long batchId,
    @NotBlank @Size(max = 24) String movementType,
    @NotNull Integer qtyDelta,
    @Size(max = 300) String remarks
) {}
