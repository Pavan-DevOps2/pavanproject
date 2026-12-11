package com.hospital.management.repository;

import com.hospital.management.entity.StoreStockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StoreStockMovementRepository extends JpaRepository<StoreStockMovement, Long> {

    @Query(
        value = """
            select m from StoreStockMovement m
            join fetch m.storeLocation l
            join fetch m.item i
            join fetch m.batch b
            left join fetch m.counterpartyStore cp
            where (:storeId is null or l.id = :storeId)
              and (:itemId is null or i.id = :itemId)
              and (:movementType is null or :movementType = '' or upper(m.movementType) = upper(:movementType))
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.referenceCode, '')) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%')))
            order by m.movedAt desc, m.id desc
            """,
        countQuery = """
            select count(m.id) from StoreStockMovement m
            join m.storeLocation l
            join m.item i
            join m.batch b
            where (:storeId is null or l.id = :storeId)
              and (:itemId is null or i.id = :itemId)
              and (:movementType is null or :movementType = '' or upper(m.movementType) = upper(:movementType))
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.referenceCode, '')) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%')))
            """
    )
    Page<StoreStockMovement> searchMovements(
        @Param("storeId") Long storeId,
        @Param("itemId") Long itemId,
        @Param("movementType") String movementType,
        @Param("q") String q,
        Pageable pageable
    );
}
