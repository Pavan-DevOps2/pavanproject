package com.hospital.management.dto;

import com.hospital.management.entity.BulkPatientPool;
import java.util.List;

public record BulkPoolSummaryResponse(
    long poolCount,
    long systemPatientCount,
    long actualPatientCount,
    List<BulkPatientPool> poolPatients
) {}
