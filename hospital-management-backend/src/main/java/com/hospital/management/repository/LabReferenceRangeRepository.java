package com.hospital.management.repository;

import com.hospital.management.entity.LabReferenceRange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LabReferenceRangeRepository extends JpaRepository<LabReferenceRange, Long> {
    @Query("""
        select r from LabReferenceRange r
        join fetch r.parameter p
        where r.parameter.id = :parameterId
          and (:includeInactive = true or r.active = true)
        order by r.approved desc, r.gender asc, r.minAgeDays asc, r.id asc
        """)
    List<LabReferenceRange> findByParameterIdOrdered(
        @Param("parameterId") Long parameterId,
        @Param("includeInactive") boolean includeInactive
    );

    boolean existsByParameterId(Long parameterId);
}
