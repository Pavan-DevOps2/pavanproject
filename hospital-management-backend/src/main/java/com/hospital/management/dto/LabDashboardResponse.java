package com.hospital.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LabDashboardResponse(
    LocalDate fromDate,
    LocalDate toDate,
    String encounterType,
    String department,
    String sampleType,
    List<String> availableDepartments,
    List<String> availableSampleTypes,
    long totalOrders,
    long opOrders,
    long ipOrders,
    long totalTests,
    long pendingCollectionCount,
    long collectedInLabCount,
    long pendingVerifyCount,
    long verifiedCount,
    long statOrders,
    long statPendingTests,
    long overdueTatCount,
    long criticalAlertsCount,
    long criticalUnnotifiedCount,
    long rejectedSamplesCount,
    long totalRedrawsCount,
    long outsourcedCount,
    long outsourcedPendingCount,
    TatBreakdown tatBreakdown,
    List<DepartmentMatrixRow> departmentMatrix,
    List<SampleTypeRow> sampleTypeBreakdown,
    List<HourlyLoadRow> hourlyLoad,
    List<DashboardOrderRow> orders,
    List<UrgentTestRow> urgentQueue,
    List<CriticalAlertRow> criticalAlerts,
    List<RejectedSampleRow> rejectedSamples,
    List<OutsourcedTestRow> outsourcedTests
) {
    public record TatBreakdown(
        double avgOrderToCollectMinutes,
        double avgCollectToEnterMinutes,
        double avgEnterToVerifyMinutes,
        double avgTotalTatHours,
        double withinSlaPercent,
        long verifiedWithTatCount,
        long withinSlaCount,
        long overdueVerifiedCount
    ) {}

    public record DepartmentMatrixRow(
        String departmentName,
        long pendingCount,
        long collectedCount,
        long enteredCount,
        long verifiedCount,
        long statPendingCount,
        long overdueTatCount,
        double avgTatHours,
        long totalCount
    ) {}

    public record SampleTypeRow(
        String sampleName,
        String sampleCode,
        long pendingCount,
        long redrawCount,
        long collectedCount,
        long enteredCount,
        long verifiedCount,
        long totalCount
    ) {}

    public record HourlyLoadRow(
        int hour,
        String label,
        long ordersCount,
        long testsCount,
        long statCount
    ) {}

    public record DashboardOrderRow(
        Long id,
        String labOrderNo,
        String encounterType,
        String patientName,
        String pmrn,
        String visitRef,
        String wardBed,
        String orderingDoctor,
        LocalDateTime orderDateTime,
        String priority,
        String status,
        int testCount,
        String testNames,
        String departmentNames,
        String sampleBarcodes,
        boolean hasPendingCollection,
        boolean hasCollected,
        boolean hasEntered,
        boolean hasVerified,
        boolean hasOverdueTat,
        boolean hasCriticalValue,
        boolean hasRejectedSample,
        boolean hasOutsourced
    ) {}

    public record UrgentTestRow(
        Long orderId,
        Long orderTestId,
        String labOrderNo,
        String encounterType,
        String patientName,
        String pmrn,
        String visitRef,
        String wardBed,
        String testName,
        String departmentName,
        String sampleBarcode,
        String priority,
        String status,
        int expectedTatHours,
        double elapsedHours,
        boolean overdue,
        LocalDateTime orderDateTime
    ) {}

    public record CriticalAlertRow(
        Long orderId,
        Long orderTestId,
        String labOrderNo,
        String encounterType,
        String patientName,
        String pmrn,
        String visitRef,
        String wardBed,
        String orderingDoctor,
        String testName,
        String departmentName,
        String sampleBarcode,
        String status,
        String criticalSummary,
        String criticalNotifiedTo,
        LocalDateTime criticalNotifiedAt,
        String criticalNotifiedBy,
        String criticalNotificationNote,
        LocalDateTime verifiedAt
    ) {}

    public record RejectedSampleRow(
        Long orderId,
        Long orderTestId,
        String labOrderNo,
        String encounterType,
        String patientName,
        String pmrn,
        String visitRef,
        String wardBed,
        String testName,
        String sampleName,
        String sampleBarcode,
        String status,
        boolean sampleRejected,
        String sampleRejectionReason,
        LocalDateTime sampleRejectedAt,
        String sampleRejectedBy,
        int redrawCount
    ) {}

    public record OutsourcedTestRow(
        Long orderId,
        Long orderTestId,
        String labOrderNo,
        String encounterType,
        String patientName,
        String pmrn,
        String visitRef,
        String testName,
        String departmentName,
        String sampleBarcode,
        String status,
        LocalDateTime orderDateTime,
        int expectedTatHours,
        double elapsedHours,
        boolean overdue
    ) {}
}
