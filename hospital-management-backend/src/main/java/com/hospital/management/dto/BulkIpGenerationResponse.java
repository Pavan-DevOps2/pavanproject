package com.hospital.management.dto;

import java.util.List;

public record BulkIpGenerationResponse(
    int totalAdmitted,
    int totalMaleAdmitted,
    int totalFemaleAdmitted,
    String dataSource,
    List<IpAdmissionResponse> admittedPatients
) {}
