package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDateTime;
import java.util.List;

public record BulkIpGenerationRequest(
    @NotEmpty(message = "At least one department entry is required")
    List<@Valid DepartmentGenderCount> items,
    LocalDateTime admitDateTime
) {
    public BulkIpGenerationRequest(List<DepartmentGenderCount> items) {
        this(items, null);
    }

    public record DepartmentGenderCount(
        @NotBlank(message = "Department is required") String department,
        @Min(value = 0, message = "Male count cannot be negative")
        @Max(value = 500, message = "Male count cannot exceed 500")
        int maleCount,
        @Min(value = 0, message = "Female count cannot be negative")
        @Max(value = 500, message = "Female count cannot exceed 500")
        int femaleCount,
        Long modelCaseSheetId
    ) {
        public DepartmentGenderCount(String department, int maleCount, int femaleCount) {
            this(department, maleCount, femaleCount, null);
        }
    }
}
