package com.hospital.management.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record OpDoctorScheduleRequest(
    @NotNull(message = "Specialization is required") Long departmentId,
    @NotBlank(message = "Doctor name is required") String doctorName,
    @NotBlank(message = "Unit name is required") String unitName,
    String dayOfWeek,
    List<String> days,
    @DecimalMin(value = "0.00", message = "Con. Fee cannot be negative") BigDecimal consultationFee,
    Boolean active
) {}
