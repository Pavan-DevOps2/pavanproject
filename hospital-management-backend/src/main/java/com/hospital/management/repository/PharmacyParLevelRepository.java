package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyParLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PharmacyParLevelRepository extends JpaRepository<PharmacyParLevel, Long> {
    Optional<PharmacyParLevel> findByStoreLocationIdAndMedicineId(Long storeLocationId, Long medicineId);

    @Query("""
        select p from PharmacyParLevel p
        join fetch p.storeLocation l
        join fetch p.medicine m
        where p.active = true
          and (:storeId is null or l.id = :storeId)
        order by l.storeName asc, m.name asc
        """)
    List<PharmacyParLevel> findByStoreFiltered(@Param("storeId") Long storeId);
}
