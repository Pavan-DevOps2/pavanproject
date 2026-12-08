package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PharmacyPaymentResponse(
    Long id,
    String receiptNo,
    Long saleId,
    String billNo,
    String ipid,
    BigDecimal amount,
    String paymentMode,
    String remarks,
    LocalDateTime paidAt,
    String createdBy
) {}
