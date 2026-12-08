package com.hospital.management.repository;

import com.hospital.management.entity.RadiologyReportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RadiologyReportTemplateRepository extends JpaRepository<RadiologyReportTemplate, Long> {
    Optional<RadiologyReportTemplate> findByTemplateCodeIgnoreCase(String templateCode);
    boolean existsByTemplateCodeIgnoreCase(String templateCode);

    @Query("""
        select t from RadiologyReportTemplate t
        left join fetch t.study s
        where (:activeOnly = false or t.active = true)
          and (:modalityType is null or trim(:modalityType) = '' or upper(t.modalityType) = upper(:modalityType))
          and (:q is null or trim(:q) = ''
               or lower(t.templateCode) like lower(concat('%', :q, '%'))
               or lower(t.templateName) like lower(concat('%', :q, '%')))
        order by t.modalityType asc, t.templateName asc
        """)
    List<RadiologyReportTemplate> search(
        @Param("q") String q,
        @Param("modalityType") String modalityType,
        @Param("activeOnly") boolean activeOnly
    );
}
