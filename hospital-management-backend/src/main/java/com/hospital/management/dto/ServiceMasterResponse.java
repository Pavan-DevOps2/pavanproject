package com.hospital.management.dto;

import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.RadiologyStudy;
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
    Long radiologyStudyId,
    String radiologyStudyCode,
    BigDecimal opRate,
    BigDecimal ipGeneralRate,
    BigDecimal ipSpecialRate,
    BigDecimal ipIcuRate,
    BigDecimal taxPercent,
    String feeType,
    boolean active
) {
    public ServiceMasterResponse(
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
        this(id, code, name, categoryId, categoryCode, categoryName, labTestId, labTestCode,
            null, null, opRate, ipGeneralRate, ipSpecialRate, ipIcuRate, taxPercent, feeType, active);
    }

    public static ServiceMasterResponse from(ServiceMaster s) {
        LabTest lt = s.getLabTest();
        RadiologyStudy rs = s.getRadiologyStudy();
        return new ServiceMasterResponse(
            s.getId(),
            s.getCode(),
            s.getName(),
            s.getCategory().getId(),
            s.getCategory().getCode(),
            s.getCategory().getName(),
            lt != null ? lt.getId() : null,
            lt != null ? lt.getTestCode() : null,
            rs != null ? rs.getId() : null,
            rs != null ? rs.getStudyCode() : null,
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
