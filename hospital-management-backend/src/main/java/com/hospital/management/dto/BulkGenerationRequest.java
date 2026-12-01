package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record BulkGenerationRequest(
    @NotEmpty(message = "At least one specialization entry is required")
    List<@Valid SpecializationCount> items
) {
    public record SpecializationCount(
        @NotBlank(message = "Specialization is required") String specialization,
        @Min(value = 0, message = "New count cannot be negative")
        @Max(value = 500, message = "New count cannot exceed 500")
        int newCount,
        @Min(value = 0, message = "Old count cannot be negative")
        @Max(value = 500, message = "Old count cannot exceed 500")
        int oldCount
    ) {}
}
