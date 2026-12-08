package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PharmacySaleRequest(
    @NotBlank @Size(max = 16) String encounterType,
    Long patientId,
    @Size(max = 32) String pmrn,
    @Size(max = 32) String opid,
    @Size(max = 32) String ipid,
    @Size(max = 160) String customerName,
    @Size(max = 20) String customerMobile,
    @Size(max = 120) String doctorName,
    LocalDate billDate,
    @DecimalMin("0.00") BigDecimal discountAmount,
    @DecimalMin("0.00") BigDecimal paidAmount,
    @Size(max = 24) String paymentMode,
    @Size(max = 500) String remarks,
    @NotEmpty @Valid List<Line> items,
    @DecimalMin("0.00") BigDecimal advanceAmount,
    Boolean applyAdvance
) {
    public PharmacySaleRequest(
        String encounterType,
        Long patientId,
        String pmrn,
        String opid,
        String ipid,
        String customerName,
        String customerMobile,
        String doctorName,
        LocalDate billDate,
        BigDecimal discountAmount,
        BigDecimal paidAmount,
        String paymentMode,
        String remarks,
        List<Line> items
    ) {
        this(encounterType, patientId, pmrn, opid, ipid, customerName, customerMobile, doctorName,
            billDate, discountAmount, paidAmount, paymentMode, remarks, items, null, null);
    }
    public record Line(
        @NotNull Long medicineId,
        Long batchId,
        @NotNull @Min(1) Integer quantity,
        @DecimalMin("0.00") BigDecimal unitPrice,
        @DecimalMin("0.00") BigDecimal gstPercent
    ) {}
}
