package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OpDashboardResponse(
    LocalDate fromDate,
    LocalDate toDate,
    String dataSource,
    String registrationType,
    long totalCount,
    long uniquePatientCount,
    long newCount,
    long oldCount,
    long newMaleCount,
    long newFemaleCount,
    long newOtherCount,
    long oldMaleCount,
    long oldFemaleCount,
    long oldOtherCount,
    long totalMaleCount,
    long totalFemaleCount,
    long totalOtherCount,
    long actualCount,
    long systemCount,
    Long previousTotalCount,
    BigDecimal previousNetCollection,
    BigDecimal grossFee,
    BigDecimal totalCharity,
    BigDecimal netCollection,
    BigDecimal newNetCollection,
    BigDecimal oldNetCollection,
    BigDecimal averageNetFee,
    long paidVisitCount,
    long freeOrZeroFeeCount,
    long discountedVisitCount,
    long pediatricCount,
    long adultCount,
    long seniorCount,
    long mlcCount,
    long abhaLinkedCount,
    long aadharLinkedCount,
    List<FeeTypeRow> feeTypeBreakdown,
    List<GroupBreakdownRow> specializationBreakdown,
    List<DoctorUnitRow> doctorUnitBreakdown,
    List<GroupBreakdownRow> patientTypeBreakdown,
    List<GroupBreakdownRow> caseTypeBreakdown,
    List<CounterCollectionRow> counterBreakdown,
    List<DailyTrendRow> dailyTrend,
    List<RosterLoadRow> todayRosterLoad,
    List<GeographyRow> topGeography
) {
    public record FeeTypeRow(
        String feeType,
        long visitCount,
        long newCount,
        long oldCount,
        BigDecimal grossFee,
        BigDecimal charity,
        BigDecimal netCollection
    ) {}

    public record GroupBreakdownRow(
        String groupKey,
        long totalCount,
        long newCount,
        long oldCount,
        long newMaleCount,
        long newFemaleCount,
        long oldMaleCount,
        long oldFemaleCount,
        long uniquePatients,
        BigDecimal grossFee,
        BigDecimal charity,
        BigDecimal netCollection
    ) {}

    public record DoctorUnitRow(
        String doctor,
        String specialization,
        String unitName,
        long newCount,
        long oldCount,
        long totalCount,
        BigDecimal grossFee,
        BigDecimal charity,
        BigDecimal netCollection
    ) {}

    public record CounterCollectionRow(
        String username,
        long totalCount,
        long newCount,
        long oldCount,
        BigDecimal grossFee,
        BigDecimal charity,
        BigDecimal netCollection,
        BigDecimal cashCollection,
        BigDecimal nonCashCollection
    ) {}

    public record DailyTrendRow(
        LocalDate date,
        long newCount,
        long oldCount,
        long totalCount,
        BigDecimal netCollection
    ) {}

    public record RosterLoadRow(
        String specialization,
        String doctorName,
        String unitName,
        BigDecimal scheduledFee,
        long todayTotalCount,
        long todayNewCount,
        long todayOldCount,
        BigDecimal todayNetCollection
    ) {}

    public record GeographyRow(
        String district,
        String mandal,
        String village,
        long visitCount,
        long uniquePatients,
        BigDecimal netCollection
    ) {}
}
