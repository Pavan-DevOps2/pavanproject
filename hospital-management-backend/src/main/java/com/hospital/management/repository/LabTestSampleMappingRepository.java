package com.hospital.management.repository;

import com.hospital.management.entity.LabTestSampleMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabTestSampleMappingRepository extends JpaRepository<LabTestSampleMapping, Long> {
    boolean existsBySampleTypeId(Long sampleTypeId);

    boolean existsByTestIdAndSampleTypeId(Long testId, Long sampleTypeId);

    Optional<LabTestSampleMapping> findByTestIdAndSampleTypeId(Long testId, Long sampleTypeId);

    @Query("""
        select m from LabTestSampleMapping m
        join fetch m.test t
        join fetch t.department
        join fetch m.sampleType s
        where m.test.id = :testId
        order by m.defaultSample desc, s.sampleName asc
        """)
    List<LabTestSampleMapping> findByTestIdDetailed(@Param("testId") Long testId);

    @Query("""
        select m from LabTestSampleMapping m
        join fetch m.test t
        join fetch t.department
        join fetch m.sampleType s
        where (:departmentId is null or t.department.id = :departmentId)
        order by t.testName asc, m.defaultSample desc, s.sampleName asc
        """)
    List<LabTestSampleMapping> findAllDetailed(@Param("departmentId") Long departmentId);
}
