package com.hospital.management.repository;

import com.hospital.management.entity.OtSafetyChecklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtSafetyChecklistRepository extends JpaRepository<OtSafetyChecklist, Long> {
    Optional<OtSafetyChecklist> findBySurgeryCaseId(Long surgeryCaseId);
    List<OtSafetyChecklist> findBySurgeryCaseIdIn(List<Long> caseIds);
}
