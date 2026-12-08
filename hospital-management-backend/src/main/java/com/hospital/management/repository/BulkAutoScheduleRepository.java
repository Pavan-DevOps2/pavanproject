package com.hospital.management.repository;

import com.hospital.management.entity.BulkAutoSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BulkAutoScheduleRepository extends JpaRepository<BulkAutoSchedule, Long> {
    List<BulkAutoSchedule> findAllByOrderByIdDesc();
    List<BulkAutoSchedule> findByEnabledTrueOrderByIdAsc();
}
