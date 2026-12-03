package com.hospital.management.dto;

import com.hospital.management.entity.OpDoctorSchedule;
import java.math.BigDecimal;

public record OpDoctorScheduleResponse(
    Long id,
    Long departmentId,
    String specialization,
    String departmentCode,
    String doctorName,
    String unitName,
    String dayOfWeek,
    BigDecimal consultationFee,
    boolean active
) {
    public static OpDoctorScheduleResponse from(OpDoctorSchedule s) {
        return new OpDoctorScheduleResponse(
            s.getId(),
            s.getDepartment() != null ? s.getDepartment().getId() : null,
            s.getDepartment() != null ? s.getDepartment().getName() : null,
            s.getDepartment() != null ? s.getDepartment().getCode() : null,
            s.getDoctorName(),
            s.getUnitName(),
            s.getDayOfWeek(),
            s.getConsultationFee(),
            s.isActive()
        );
    }
}
