package com.hospital.management.repository;

import com.hospital.management.entity.ClinicalModelCaseSheet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClinicalModelCaseSheetRepository extends JpaRepository<ClinicalModelCaseSheet, Long> {
    List<ClinicalModelCaseSheet> findAllByOrderBySpecializationAscDiagnosisNameAsc();

    List<ClinicalModelCaseSheet> findByActiveTrueOrderBySpecializationAscDiagnosisNameAsc();

    Optional<ClinicalModelCaseSheet> findByCaseSheetCodeIgnoreCase(String caseSheetCode);

    boolean existsByCaseSheetCodeIgnoreCase(String caseSheetCode);

    boolean existsByCaseSheetCodeIgnoreCaseAndIdNot(String caseSheetCode, Long id);

    List<ClinicalModelCaseSheet> findBySpecializationIgnoreCaseAndActiveTrueOrderByIdAsc(String specialization);
}
