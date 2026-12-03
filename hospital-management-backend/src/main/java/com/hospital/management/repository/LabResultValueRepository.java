package com.hospital.management.repository;

import com.hospital.management.entity.LabResultValue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabResultValueRepository extends JpaRepository<LabResultValue, Long> {
    List<LabResultValue> findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(Long labOrderTestId);
}
