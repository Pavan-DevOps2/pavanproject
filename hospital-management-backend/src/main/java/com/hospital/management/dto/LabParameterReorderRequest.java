package com.hospital.management.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record LabParameterReorderRequest(
    @NotEmpty(message = "Ordered parameter IDs are required")
    List<Long> orderedParameterIds
) {}
