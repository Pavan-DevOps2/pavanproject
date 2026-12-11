package com.hospital.management.repository;

import com.hospital.management.entity.OtAnesthesiaRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtAnesthesiaRecordRepository extends JpaRepository<OtAnesthesiaRecord, Long> {
    Optional<OtAnesthesiaRecord> findBySurgeryCaseId(Long surgeryCaseId);
    List<OtAnesthesiaRecord> findBySurgeryCaseIdIn(List<Long> caseIds);
}
