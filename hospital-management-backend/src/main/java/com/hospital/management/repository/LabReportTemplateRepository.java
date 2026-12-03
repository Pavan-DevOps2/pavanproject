package com.hospital.management.repository;

import com.hospital.management.entity.LabReportTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LabReportTemplateRepository extends JpaRepository<LabReportTemplate, Long> {
    Optional<LabReportTemplate> findByTemplateCodeIgnoreCase(String templateCode);

    boolean existsByTemplateCodeIgnoreCase(String templateCode);

    boolean existsByTemplateCodeIgnoreCaseAndIdNot(String templateCode, Long id);

    @Query("""
        select t from LabReportTemplate t
        where (:active is null or t.active = :active)
          and (:templateType is null or upper(t.templateType) = upper(:templateType))
          and (:search is null
               or lower(t.templateCode) like lower(concat('%', :search, '%'))
               or lower(t.templateName) like lower(concat('%', :search, '%')))
        """)
    Page<LabReportTemplate> search(
        @Param("search") String search,
        @Param("templateType") String templateType,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
