package com.hospital.management.repository;

import com.hospital.management.entity.MrdDeficiencyTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MrdDeficiencyTemplateRepository extends JpaRepository<MrdDeficiencyTemplate, Long> {
    Optional<MrdDeficiencyTemplate> findByItemCodeIgnoreCase(String itemCode);
    boolean existsByItemCodeIgnoreCase(String itemCode);
    List<MrdDeficiencyTemplate> findByActiveTrueOrderByDisplayOrderAscItemNameAsc();

    @Query("""
        select t from MrdDeficiencyTemplate t
        where (:activeOnly = false or t.active = true)
          and (:q = '' or lower(t.itemCode) like lower(concat('%', :q, '%'))
               or lower(t.itemName) like lower(concat('%', :q, '%'))
               or lower(t.category) like lower(concat('%', :q, '%')))
        order by t.displayOrder asc, t.itemName asc
        """)
    List<MrdDeficiencyTemplate> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
