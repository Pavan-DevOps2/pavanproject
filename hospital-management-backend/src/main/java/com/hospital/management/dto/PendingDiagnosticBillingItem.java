package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PendingDiagnosticBillingItem(
    String orderType,
    Long orderId,
    String orderNo,
    String encounterType,
    String opid,
    String ipid,
    Long patientId,
    String patientName,
    String pmrn,
    String orderingDoctor,
    LocalDateTime orderDateTime,
    String priority,
    Long serviceId,
    String itemCode,
    String itemName,
    String categoryName,
    Long labTestId,
    Long radiologyStudyId,
    BigDecimal unitPrice
) {}
