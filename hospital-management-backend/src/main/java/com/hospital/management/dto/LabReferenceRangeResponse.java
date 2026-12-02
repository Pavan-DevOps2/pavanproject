package com.hospital.management.dto;

import com.hospital.management.entity.LabReferenceRange;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LabReferenceRangeResponse(
    Long id,
    Long parameterId,
    String parameterName,
    String gender,
    Integer minAgeDays,
    Integer maxAgeDays,
    BigDecimal normalLow,
    BigDecimal normalHigh,
    BigDecimal criticalLow,
    BigDecimal criticalHigh,
    String displayRange,
    String methodName,
    LocalDate effectiveFrom,
    LocalDate effectiveTo,
    String applicableConditions,
    boolean approved,
    String approvedBy,
    boolean active
) {
    public static LabReferenceRangeResponse from(LabReferenceRange entity) {
        return new LabReferenceRangeResponse(
            entity.getId(),
            entity.getParameter().getId(),
            entity.getParameter().getParameterName(),
            entity.getGender(),
            entity.getMinAgeDays(),
            entity.getMaxAgeDays(),
            entity.getNormalLow(),
            entity.getNormalHigh(),
            entity.getCriticalLow(),
            entity.getCriticalHigh(),
            entity.getDisplayRange(),
            entity.getMethodName(),
            entity.getEffectiveFrom(),
            entity.getEffectiveTo(),
            entity.getApplicableConditions(),
            entity.isApproved(),
            entity.getApprovedBy(),
            entity.isActive()
        );
    }
}
