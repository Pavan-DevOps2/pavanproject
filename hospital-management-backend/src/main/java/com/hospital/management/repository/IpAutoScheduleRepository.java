package com.hospital.management.repository;

import com.hospital.management.entity.IpAutoSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IpAutoScheduleRepository extends JpaRepository<IpAutoSchedule, Long> {
    List<IpAutoSchedule> findAllByOrderByIdDesc();

    List<IpAutoSchedule> findByEnabledTrueOrderByIdAsc();
}
