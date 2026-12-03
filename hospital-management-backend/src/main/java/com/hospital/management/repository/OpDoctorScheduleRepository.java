package com.hospital.management.repository;

import com.hospital.management.entity.OpDoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpDoctorScheduleRepository extends JpaRepository<OpDoctorSchedule, Long> {
    List<OpDoctorSchedule> findAllByOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc();

    List<OpDoctorSchedule> findByActiveTrueOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc();

    boolean existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCase(
        Long departmentId,
        String doctorName,
        String unitName,
        String dayOfWeek
    );

    boolean existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCaseAndIdNot(
        Long departmentId,
        String doctorName,
        String unitName,
        String dayOfWeek,
        Long id
    );
}
