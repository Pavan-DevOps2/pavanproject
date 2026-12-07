package com.hospital.management.repository;

import com.hospital.management.entity.PharmacySaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PharmacySaleItemRepository extends JpaRepository<PharmacySaleItem, Long> {
    @Query("""
        select i from PharmacySaleItem i
        join fetch i.medicine m
        join fetch i.batch b
        where i.sale.id in :saleIds
        order by i.id asc
        """)
    List<PharmacySaleItem> findBySaleIds(@Param("saleIds") List<Long> saleIds);

    @Query("""
        select i from PharmacySaleItem i
        join fetch i.medicine m
        join fetch i.batch b
        where i.sale.id = :saleId
        order by i.id asc
        """)
    List<PharmacySaleItem> findBySaleId(@Param("saleId") Long saleId);
}
