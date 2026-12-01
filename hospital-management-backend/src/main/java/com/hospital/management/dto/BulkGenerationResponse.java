package com.hospital.management.dto;

import java.util.List;

public record BulkGenerationResponse(
    int totalGenerated,
    int totalNewGenerated,
    int totalOldGenerated,
    String dataSource,
    List<ReportItemResponse> generatedPatients
) {}
