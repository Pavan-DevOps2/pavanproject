package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDateTime;
import java.util.List;

public record BulkGenerationRequest(
    @NotEmpty(message = "At least one specialization entry is required")
    List<@Valid SpecializationCount> items,
    LocalDateTime registrationDateTime
) {
    public BulkGenerationRequest(List<SpecializationCount> items) {
        this(items, null);
    }

    public record SpecializationCount(
        @NotBlank(message = "Specialization is required") String specialization,
        @Min(value = 0, message = "New male count cannot be negative")
        @Max(value = 500, message = "New male count cannot exceed 500")
        int newMaleCount,
        @Min(value = 0, message = "New female count cannot be negative")
        @Max(value = 500, message = "New female count cannot exceed 500")
        int newFemaleCount,
        @Min(value = 0, message = "Old male count cannot be negative")
        @Max(value = 500, message = "Old male count cannot exceed 500")
        int oldMaleCount,
        @Min(value = 0, message = "Old female count cannot be negative")
        @Max(value = 500, message = "Old female count cannot exceed 500")
        int oldFemaleCount
    ) {
        public int totalCount() {
            return newMaleCount + newFemaleCount + oldMaleCount + oldFemaleCount;
        }
    }
}
