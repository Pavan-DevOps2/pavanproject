package com.hospital.management.repository;

import com.hospital.management.entity.StoreParLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StoreParLevelRepository extends JpaRepository<StoreParLevel, Long> {
    Optional<StoreParLevel> findByStoreLocationIdAndItemId(Long storeLocationId, Long itemId);

    @Query("""
        select p from StoreParLevel p
        join fetch p.storeLocation l
        join fetch p.item i
        where p.active = true
          and (:storeId is null or l.id = :storeId)
        order by l.storeName asc, i.name asc
        """)
    List<StoreParLevel> findByStoreFiltered(@Param("storeId") Long storeId);
}
