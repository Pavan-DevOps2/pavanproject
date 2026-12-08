package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PharmacyIpAdvanceResponse(
    Long id,
    String receiptNo,
    String ipid,
    String pmrn,
    String patientName,
    BigDecimal amount,
    String paymentMode,
    String entryType,
    String referenceNo,
    String remarks,
    LocalDateTime receivedAt,
    boolean cancelled,
    String createdBy
) {}
