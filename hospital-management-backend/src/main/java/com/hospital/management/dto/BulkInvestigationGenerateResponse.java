package com.hospital.management.dto;

import java.util.List;

public record BulkInvestigationGenerateResponse(
    String encounterType,
    int patientsProcessed,
    int billsOrChargesCreated,
    int ordersVerified,
    int testsReported,
    List<LabOrderResponse> generatedOrders
) {}
