package com.hospital.management.repository;

import com.hospital.management.entity.PharmacySupplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PharmacySupplierRepository extends JpaRepository<PharmacySupplier, Long> {
    boolean existsBySupplierCodeIgnoreCase(String supplierCode);

    Optional<PharmacySupplier> findBySupplierCodeIgnoreCase(String supplierCode);

    @Query("""
        select s from PharmacySupplier s
        where (:q is null or trim(:q) = ''
            or lower(s.supplierCode) like lower(concat('%', :q, '%'))
            or lower(s.name) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.contactPerson, '')) like lower(concat('%', :q, '%'))
            or coalesce(s.phone, '') like concat('%', :q, '%'))
          and (:activeOnly = false or s.active = true)
        order by s.name asc, s.id asc
        """)
    List<PharmacySupplier> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
