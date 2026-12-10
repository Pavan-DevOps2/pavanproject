package com.hospital.management.repository;

import com.hospital.management.entity.DiagnosticAutoRunLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiagnosticAutoRunLogRepository extends JpaRepository<DiagnosticAutoRunLog, Long> {
    List<DiagnosticAutoRunLog> findAllByOrderByRunAtDescIdDesc(Pageable pageable);

    List<DiagnosticAutoRunLog> findByScheduleIdOrderByRunAtDescIdDesc(Long scheduleId, Pageable pageable);
}
