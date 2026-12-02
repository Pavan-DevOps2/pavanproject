package com.hospital.management.dto;

import java.time.LocalDateTime;
import java.util.List;

public record LabOperationReportResponse(
    String encounterType,
    String groupBy,
    long totalOrders,
    long totalTests,
    long pendingTests,
    long collectedTests,
    long enteredTests,
    long verifiedTests,
    long billedTests,
    long freeBulkTests,
    long unbilledTests,
    long statTests,
    long actualCount,
    long systemCount,
    List<LabReportSummaryRow> breakdown,
    List<LabReportItemRow> records
) {
    public record LabReportSummaryRow(
        String label,
        String subLabel,
        long orderCount,
        long testCount,
        long pendingCount,
        long collectedCount,
        long enteredCount,
        long verifiedCount,
        long billedCount,
        long freeCount,
        long statCount
    ) {}

    public record LabReportItemRow(
        Long orderTestId,
        Long orderId,
        String labOrderNo,
        LocalDateTime orderDateTime,
        Long patientId,
        String pmrn,
        String encounterNo,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String formattedAddress,
        String dataSource,
        String specialization,
        String doctor,
        String wardName,
        String bedNumber,
        String bedType,
        String patientType,
        String unitName,
        String feeType,
        String labDepartment,
        Long testId,
        String testCode,
        String testName,
        String testType,
        String sampleName,
        String sampleBarcode,
        String priority,
        String billingStatus,
        String billRefNo,
        String status,
        LocalDateTime collectedAt,
        LocalDateTime enteredAt,
        String enteredBy,
        LocalDateTime verifiedAt,
        String verifiedBy
    ) {}
}
