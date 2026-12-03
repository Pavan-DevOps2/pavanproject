package com.hospital.management.repository;

import com.hospital.management.entity.LabReportParameterMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LabReportParameterMappingRepository extends JpaRepository<LabReportParameterMapping, Long> {
    @Query("""
        select rpm from LabReportParameterMapping rpm
        join fetch rpm.parameter p
        where rpm.testReportMapping.id = :mappingId
        order by rpm.displayOrder asc, rpm.id asc
        """)
    List<LabReportParameterMapping> findByTestReportMappingIdOrdered(@Param("mappingId") Long mappingId);

    void deleteByTestReportMappingId(Long mappingId);
}
