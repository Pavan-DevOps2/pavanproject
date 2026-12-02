package com.hospital.management.repository;

import com.hospital.management.entity.LabSampleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LabSampleTypeRepository extends JpaRepository<LabSampleType, Long> {
    Optional<LabSampleType> findBySampleCodeIgnoreCase(String sampleCode);

    boolean existsBySampleCodeIgnoreCase(String sampleCode);

    boolean existsBySampleCodeIgnoreCaseAndIdNot(String sampleCode, Long id);

    @Query("""
        select s from LabSampleType s
        where (:active is null or s.active = :active)
          and (:search is null
               or lower(s.sampleCode) like lower(concat('%', :search, '%'))
               or lower(s.sampleName) like lower(concat('%', :search, '%'))
               or lower(coalesce(s.containerName, '')) like lower(concat('%', :search, '%')))
        """)
    Page<LabSampleType> search(
        @Param("search") String search,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
