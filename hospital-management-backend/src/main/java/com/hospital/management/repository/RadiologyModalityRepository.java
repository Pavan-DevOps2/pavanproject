package com.hospital.management.repository;

import com.hospital.management.entity.RadiologyModality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RadiologyModalityRepository extends JpaRepository<RadiologyModality, Long> {
    Optional<RadiologyModality> findByModalityCodeIgnoreCase(String modalityCode);
    boolean existsByModalityCodeIgnoreCase(String modalityCode);
    boolean existsByModalityNameIgnoreCase(String modalityName);

    @Query("""
        select m from RadiologyModality m
        where (:activeOnly = false or m.active = true)
          and (:q is null or trim(:q) = ''
               or lower(m.modalityCode) like lower(concat('%', :q, '%'))
               or lower(m.modalityName) like lower(concat('%', :q, '%'))
               or lower(m.modalityType) like lower(concat('%', :q, '%')))
        order by m.modalityName asc
        """)
    List<RadiologyModality> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
