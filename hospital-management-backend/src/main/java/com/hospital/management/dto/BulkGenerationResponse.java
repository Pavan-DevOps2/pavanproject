package com.hospital.management.dto;

import java.util.List;

public record BulkGenerationResponse(
    int totalGenerated,
    int totalNewGenerated,
    int totalOldGenerated,
    int totalMaleGenerated,
    int totalFemaleGenerated,
    String dataSource,
    List<ReportItemResponse> generatedPatients
) {}
