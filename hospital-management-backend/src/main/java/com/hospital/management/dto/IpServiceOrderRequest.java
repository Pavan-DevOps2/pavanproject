package com.hospital.management.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record IpServiceOrderRequest(
    @NotBlank(message = "IPID is required")
    String ipid,
    Long serviceId,
    String serviceName,
    String categoryName,
    @Min(value = 1, message = "Quantity must be at least 1")
    Integer quantity,
    BigDecimal estimatedRate,
    String priority,
    String orderedBy,
    LocalDateTime scheduledAt,
    Boolean postToBilling,
    String notes
) {}
