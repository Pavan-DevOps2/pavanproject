package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyStoreLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PharmacyStoreLocationRepository extends JpaRepository<PharmacyStoreLocation, Long> {
    Optional<PharmacyStoreLocation> findByStoreCodeIgnoreCase(String storeCode);
    Optional<PharmacyStoreLocation> findByWardId(Long wardId);
    Optional<PharmacyStoreLocation> findFirstByStoreTypeAndActiveTrueOrderByIdAsc(String storeType);
    List<PharmacyStoreLocation> findByActiveTrueOrderByStoreTypeAscStoreNameAsc();

    @Query("""
        select l from PharmacyStoreLocation l
        left join fetch l.ward w
        where (:activeOnly = false or l.active = true)
          and (:storeType is null or :storeType = '' or upper(l.storeType) = upper(:storeType))
        order by case l.storeType
            when 'MAIN_PHARMACY' then 1
            when 'WARD' then 2
            when 'OT' then 3
            when 'LAB' then 4
            when 'RADIOLOGY' then 5
            else 6 end, l.storeName asc
        """)
    List<PharmacyStoreLocation> findFiltered(@Param("storeType") String storeType, @Param("activeOnly") boolean activeOnly);
}
