package com.hospital.management.repository;

import com.hospital.management.entity.StoreLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StoreLocationRepository extends JpaRepository<StoreLocation, Long> {
    Optional<StoreLocation> findByStoreCodeIgnoreCase(String storeCode);
    Optional<StoreLocation> findByWardId(Long wardId);
    Optional<StoreLocation> findFirstByStoreTypeAndActiveTrueOrderByIdAsc(String storeType);
    List<StoreLocation> findByActiveTrueOrderByStoreTypeAscStoreNameAsc();
    List<StoreLocation> findAllByOrderByStoreTypeAscStoreNameAsc();

    @Query("""
        select l from StoreLocation l
        left join fetch l.ward w
        where (:activeOnly = false or l.active = true)
          and (:storeType is null or :storeType = '' or upper(l.storeType) = upper(:storeType))
        order by case l.storeType
            when 'CENTRAL' then 1
            when 'WARD' then 2
            when 'OT' then 3
            when 'LAB' then 4
            when 'RADIOLOGY' then 5
            when 'MRD' then 6
            else 7 end, l.storeName asc
        """)
    List<StoreLocation> findFiltered(@Param("storeType") String storeType, @Param("activeOnly") boolean activeOnly);
}
