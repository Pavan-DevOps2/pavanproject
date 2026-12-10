package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OpPharmacyPrescriptionResponse(
    Long consultationId,
    String opid,
    String pmrn,
    String patientName,
    String doctorName,
    String specialization,
    LocalDate consultationDate,
    String consultationStatus,
    String provisionalDiagnosis,
    LocalDateTime updatedAt,
    List<String> existingBillNos,
    List<Item> items
) {
    public record Item(
        Long id,
        Long medicineId,
        String drugName,
        String dose,
        String route,
        String frequency,
        Integer durationDays,
        Integer quantity,
        String instructions,
        boolean inStock,
        Long matchedMedicineId,
        String matchedItemCode,
        String matchedMedicineName,
        Integer availableQty,
        BigDecimal defaultSaleRate,
        String unitName
    ) {}
}
