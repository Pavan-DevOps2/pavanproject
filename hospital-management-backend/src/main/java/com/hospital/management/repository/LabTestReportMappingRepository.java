package com.hospital.management.repository;

import com.hospital.management.entity.LabTestReportMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabTestReportMappingRepository extends JpaRepository<LabTestReportMapping, Long> {
    boolean existsByTestIdAndTemplateId(Long testId, Long templateId);

    boolean existsByTemplateId(Long templateId);

    Optional<LabTestReportMapping> findByTestIdAndTemplateId(Long testId, Long templateId);

    @Query("""
        select m from LabTestReportMapping m
        join fetch m.test t
        join fetch m.template tpl
        where m.test.id = :testId
        order by m.defaultMapping desc, tpl.templateName asc
        """)
    List<LabTestReportMapping> findByTestIdDetailed(@Param("testId") Long testId);

    @Query("""
        select m from LabTestReportMapping m
        join fetch m.test t
        join fetch m.template tpl
        where m.id = :id
        """)
    Optional<LabTestReportMapping> findDetailedById(@Param("id") Long id);
}
