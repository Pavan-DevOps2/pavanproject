package com.hospital.management.repository;

import com.hospital.management.entity.MedicineMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicineMasterRepository extends JpaRepository<MedicineMaster, Long> {
    boolean existsByItemCodeIgnoreCase(String itemCode);

    Optional<MedicineMaster> findByItemCodeIgnoreCase(String itemCode);

    @Query("""
        select m from MedicineMaster m
        where (:q is null or trim(:q) = ''
            or lower(m.itemCode) like lower(concat('%', :q, '%'))
            or lower(m.name) like lower(concat('%', :q, '%'))
            or lower(coalesce(m.genericName, '')) like lower(concat('%', :q, '%'))
            or lower(coalesce(m.manufacturer, '')) like lower(concat('%', :q, '%')))
          and (:category is null or trim(:category) = '' or upper(m.category) = upper(:category))
          and (:activeOnly = false or m.active = true)
        order by m.name asc, m.id asc
        """)
    List<MedicineMaster> search(
        @Param("q") String q,
        @Param("category") String category,
        @Param("activeOnly") boolean activeOnly
    );
}
