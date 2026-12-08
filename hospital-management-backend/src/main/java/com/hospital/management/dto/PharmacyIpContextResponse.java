package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PharmacyIpContextResponse(
    Long ipAdmissionId,
    String ipid,
    String pmrn,
    String patientName,
    String mobileNumber,
    String wardName,
    String bedNumber,
    String doctorName,
    String admissionStatus,
    String dischargeSummaryCode,
    String dischargeSummaryStatus,
    boolean pharmacyCleared,
    BigDecimal totalIpPharmacyBilled,
    BigDecimal totalAdvanceCollected,
    BigDecimal totalAdvanceRefunded,
    BigDecimal totalAdvanceAdjusted,
    BigDecimal availableAdvanceBalance,
    BigDecimal totalDirectPaid,
    BigDecimal totalDueBalance,
    List<MarOrderSummary> activeMarOrders,
    List<RoundMedicationNote> roundMedications,
    List<PharmacySaleResponse> issuedSales,
    List<PharmacyIpAdvanceResponse> advances,
    List<PharmacyPaymentResponse> payments
) {
    public record MarOrderSummary(
        Long id,
        String orderCode,
        String drugName,
        String dose,
        String route,
        String frequency,
        String scheduleTimes,
        String orderedByDoctor,
        LocalDate startDate,
        LocalDate endDate,
        String instructions,
        String status
    ) {}

    public record RoundMedicationNote(
        Long id,
        String roundCode,
        LocalDateTime roundDateTime,
        String roundType,
        String doctorName,
        String medications
    ) {}
}
