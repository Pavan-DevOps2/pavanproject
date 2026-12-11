package com.hospital.management.repository;

import com.hospital.management.entity.OtPacAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtPacAssessmentRepository extends JpaRepository<OtPacAssessment, Long> {
    Optional<OtPacAssessment> findBySurgeryCaseId(Long surgeryCaseId);
    List<OtPacAssessment> findBySurgeryCaseIdIn(List<Long> caseIds);
}
