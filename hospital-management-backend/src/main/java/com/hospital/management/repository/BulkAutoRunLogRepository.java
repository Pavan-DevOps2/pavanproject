package com.hospital.management.repository;

import com.hospital.management.entity.BulkAutoRunLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BulkAutoRunLogRepository extends JpaRepository<BulkAutoRunLog, Long> {
    List<BulkAutoRunLog> findAllByOrderByRunAtDescIdDesc(Pageable pageable);
    List<BulkAutoRunLog> findByScheduleIdOrderByRunAtDescIdDesc(Long scheduleId, Pageable pageable);
}
