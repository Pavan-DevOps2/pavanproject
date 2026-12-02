package com.hospital.management.dto;

import com.hospital.management.entity.OpDepartment;
import java.util.Arrays;
import java.util.List;

public record OpDepartmentResponse(
    Long id,
    String name,
    String code,
    List<String> doctors,
    String doctorsText,
    Integer minAge,
    Integer maxAge,
    boolean active
) {
    public static OpDepartmentResponse from(OpDepartment dept) {
        List<String> doctorList = parseDoctors(dept.getDoctors());
        return new OpDepartmentResponse(
            dept.getId(),
            dept.getName(),
            dept.getCode(),
            doctorList,
            String.join(", ", doctorList),
            dept.getMinAge(),
            dept.getMaxAge(),
            dept.isActive()
        );
    }

    public static List<String> parseDoctors(String doctorsCsv) {
        if (doctorsCsv == null || doctorsCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(doctorsCsv.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList();
    }
}
