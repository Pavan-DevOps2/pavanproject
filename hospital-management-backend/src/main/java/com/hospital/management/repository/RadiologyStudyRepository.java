package com.hospital.management.repository;

import com.hospital.management.entity.RadiologyStudy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RadiologyStudyRepository extends JpaRepository<RadiologyStudy, Long> {
    Optional<RadiologyStudy> findByStudyCodeIgnoreCase(String studyCode);
    boolean existsByStudyCodeIgnoreCase(String studyCode);

    @Query("""
        select s from RadiologyStudy s
        join fetch s.modality m
        where (:activeOnly = false or s.active = true)
          and (:modalityType is null or trim(:modalityType) = '' or upper(m.modalityType) = upper(:modalityType))
          and (:q is null or trim(:q) = ''
               or lower(s.studyCode) like lower(concat('%', :q, '%'))
               or lower(s.studyName) like lower(concat('%', :q, '%'))
               or lower(coalesce(s.bodyPart, '')) like lower(concat('%', :q, '%')))
        order by m.modalityType asc, s.studyName asc
        """)
    List<RadiologyStudy> search(
        @Param("q") String q,
        @Param("modalityType") String modalityType,
        @Param("activeOnly") boolean activeOnly
    );

    @Query("select s from RadiologyStudy s join fetch s.modality where s.id = :id")
    Optional<RadiologyStudy> findDetailedById(@Param("id") Long id);
}
