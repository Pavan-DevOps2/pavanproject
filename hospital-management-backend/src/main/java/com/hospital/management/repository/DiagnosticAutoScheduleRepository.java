package com.hospital.management.repository;

import com.hospital.management.entity.DiagnosticAutoSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiagnosticAutoScheduleRepository extends JpaRepository<DiagnosticAutoSchedule, Long> {
    List<DiagnosticAutoSchedule> findAllByOrderByIdDesc();

    List<DiagnosticAutoSchedule> findByEnabledTrueOrderByIdAsc();
}
