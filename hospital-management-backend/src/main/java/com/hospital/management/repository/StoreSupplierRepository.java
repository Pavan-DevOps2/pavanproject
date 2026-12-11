package com.hospital.management.repository;

import com.hospital.management.entity.StoreSupplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StoreSupplierRepository extends JpaRepository<StoreSupplier, Long> {
    boolean existsBySupplierCodeIgnoreCase(String supplierCode);

    Optional<StoreSupplier> findBySupplierCodeIgnoreCase(String supplierCode);

    @Query("""
        select s from StoreSupplier s
        where (:q is null or trim(:q) = ''
            or lower(s.supplierCode) like lower(concat('%', :q, '%'))
            or lower(s.name) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.contactPerson, '')) like lower(concat('%', :q, '%'))
            or coalesce(s.phone, '') like concat('%', :q, '%'))
          and (:activeOnly = false or s.active = true)
        order by s.name asc, s.id asc
        """)
    List<StoreSupplier> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
