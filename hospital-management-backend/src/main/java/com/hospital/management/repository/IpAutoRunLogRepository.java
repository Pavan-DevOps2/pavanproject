package com.hospital.management.repository;

import com.hospital.management.entity.IpAutoRunLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IpAutoRunLogRepository extends JpaRepository<IpAutoRunLog, Long> {
    List<IpAutoRunLog> findAllByOrderByRunAtDescIdDesc(Pageable pageable);

    List<IpAutoRunLog> findByScheduleIdOrderByRunAtDescIdDesc(Long scheduleId, Pageable pageable);
}
