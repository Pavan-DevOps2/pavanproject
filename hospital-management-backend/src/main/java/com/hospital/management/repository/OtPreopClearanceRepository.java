package com.hospital.management.repository;

import com.hospital.management.entity.OtPreopClearance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtPreopClearanceRepository extends JpaRepository<OtPreopClearance, Long> {
    Optional<OtPreopClearance> findBySurgeryCaseId(Long surgeryCaseId);
    List<OtPreopClearance> findBySurgeryCaseIdIn(List<Long> caseIds);
}
