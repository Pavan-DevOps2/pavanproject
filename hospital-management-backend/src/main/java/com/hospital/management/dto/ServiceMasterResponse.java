package com.hospital.management.dto;

import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.ServiceMaster;
import java.math.BigDecimal;

public record ServiceMasterResponse(
    Long id,
    String code,
    String name,
    Long categoryId,
    String categoryCode,
    String categoryName,
    Long labTestId,
    String labTestCode,
    BigDecimal opRate,
    BigDecimal ipGeneralRate,
    BigDecimal ipSpecialRate,
    BigDecimal ipIcuRate,
    BigDecimal taxPercent,
    String feeType,
    boolean active
) {
    public static ServiceMasterResponse from(ServiceMaster s) {
        LabTest lt = s.getLabTest();
        return new ServiceMasterResponse(
            s.getId(),
            s.getCode(),
            s.getName(),
            s.getCategory().getId(),
            s.getCategory().getCode(),
            s.getCategory().getName(),
            lt != null ? lt.getId() : null,
            lt != null ? lt.getTestCode() : null,
            s.getOpRate(),
            s.getIpGeneralRate(),
            s.getIpSpecialRate(),
            s.getIpIcuRate(),
            s.getTaxPercent(),
            s.getFeeType() != null && !s.getFeeType().isBlank() ? s.getFeeType() : "Cash",
            s.isActive()
        );
    }
}
