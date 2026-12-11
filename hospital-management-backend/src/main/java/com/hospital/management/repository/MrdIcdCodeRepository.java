package com.hospital.management.repository;

import com.hospital.management.entity.MrdIcdCode;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MrdIcdCodeRepository extends JpaRepository<MrdIcdCode, Long> {
    Optional<MrdIcdCode> findByIcdCodeIgnoreCase(String icdCode);
    boolean existsByIcdCodeIgnoreCase(String icdCode);

    @Query("""
        select c from MrdIcdCode c
        where (:activeOnly = false or c.active = true)
          and (:category is null or :category = '' or upper(c.category) = upper(:category))
          and (:q = '' or lower(c.icdCode) like lower(concat('%', :q, '%'))
               or lower(c.title) like lower(concat('%', :q, '%'))
               or lower(coalesce(c.chapter, '')) like lower(concat('%', :q, '%')))
        order by c.icdCode asc
        """)
    List<MrdIcdCode> search(
        @Param("q") String q,
        @Param("category") String category,
        @Param("activeOnly") boolean activeOnly,
        Pageable pageable
    );
}
