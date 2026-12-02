package com.hospital.management.repository;

import com.hospital.management.entity.LabTestParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabTestParameterRepository extends JpaRepository<LabTestParameter, Long> {
    Optional<LabTestParameter> findByTestIdAndParameterCodeIgnoreCase(Long testId, String parameterCode);

    boolean existsByTestIdAndParameterCodeIgnoreCase(Long testId, String parameterCode);

    boolean existsByTestIdAndParameterCodeIgnoreCaseAndIdNot(Long testId, String parameterCode, Long id);

    @Query("""
        select p from LabTestParameter p
        join fetch p.test t
        where p.test.id = :testId
          and (:includeInactive = true or p.active = true)
        order by p.displayOrder asc, p.id asc
        """)
    List<LabTestParameter> findByTestIdOrdered(
        @Param("testId") Long testId,
        @Param("includeInactive") boolean includeInactive
    );
}
