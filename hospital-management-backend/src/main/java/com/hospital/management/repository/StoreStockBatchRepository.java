package com.hospital.management.repository;

import com.hospital.management.entity.StoreStockBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StoreStockBatchRepository extends JpaRepository<StoreStockBatch, Long> {

    Optional<StoreStockBatch> findFirstByStoreLocationIdAndItemIdAndBatchNoIgnoreCaseAndActiveTrue(
        Long storeLocationId,
        Long itemId,
        String batchNo
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from StoreStockBatch b
        where b.id = :id
        """)
    Optional<StoreStockBatch> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from StoreStockBatch b
        where b.storeLocation.id = :storeId
          and b.item.id = :itemId
          and b.active = true
          and b.availableQty > 0
          and (b.expiryDate is null or b.expiryDate >= :today)
        order by case when b.expiryDate is null then 1 else 0 end asc, b.expiryDate asc, b.id asc
        """)
    List<StoreStockBatch> findAvailableBatchesFefoForUpdate(
        @Param("storeId") Long storeId,
        @Param("itemId") Long itemId,
        @Param("today") LocalDate today
    );

    @Query(
        value = """
            select b from StoreStockBatch b
            join fetch b.storeLocation l
            join fetch b.item i
            left join fetch b.supplier s
            where (:storeId is null or l.id = :storeId)
              and (:itemId is null or i.id = :itemId)
              and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
              and (:inStockOnly = false or b.availableQty > 0)
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%'))
                   or lower(l.storeName) like lower(concat('%', :q, '%')))
            order by case when b.expiryDate is null then 1 else 0 end asc, b.expiryDate asc, b.id desc
            """,
        countQuery = """
            select count(b.id) from StoreStockBatch b
            join b.storeLocation l
            join b.item i
            where (:storeId is null or l.id = :storeId)
              and (:itemId is null or i.id = :itemId)
              and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
              and (:inStockOnly = false or b.availableQty > 0)
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%'))
                   or lower(l.storeName) like lower(concat('%', :q, '%')))
            """
    )
    Page<StoreStockBatch> searchBatches(
        @Param("storeId") Long storeId,
        @Param("itemId") Long itemId,
        @Param("itemGroup") String itemGroup,
        @Param("q") String q,
        @Param("inStockOnly") boolean inStockOnly,
        Pageable pageable
    );

    @Query("""
        select
            i.id,
            i.itemCode,
            i.name,
            i.itemGroup,
            i.category,
            i.uom,
            i.centralReorderLevel,
            coalesce(sum(case when l.storeType = 'CENTRAL' then b.availableQty else 0 end), 0),
            coalesce(sum(case when l.storeType = 'PHARMACY' then b.availableQty else 0 end), 0),
            coalesce(sum(case when l.storeType not in ('CENTRAL', 'PHARMACY') then b.availableQty else 0 end), 0),
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(b.availableQty * b.mrp), 0),
            min(case when b.availableQty > 0 then b.expiryDate else null end)
        from StoreItem i
        left join StoreStockBatch b on b.item = i and b.active = true and b.availableQty > 0
        left join b.storeLocation l
        where i.active = true
          and upper(i.itemGroup) <> 'MEDICINE'
          and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
          and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
               or lower(i.name) like lower(concat('%', :q, '%'))
               or lower(i.category) like lower(concat('%', :q, '%')))
        group by i.id, i.itemCode, i.name, i.itemGroup, i.category, i.uom, i.centralReorderLevel
        order by i.name asc, i.id asc
        """)
    List<Object[]> aggregateTotalHospitalStock(
        @Param("q") String q,
        @Param("itemGroup") String itemGroup
    );

    @Query("""
        select
            l.id,
            l.storeCode,
            l.storeName,
            l.storeType,
            i.id,
            i.itemCode,
            i.name,
            i.itemGroup,
            i.uom,
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(b.availableQty * b.mrp), 0),
            min(case when b.availableQty > 0 then b.expiryDate else null end)
        from StoreStockBatch b
        join b.storeLocation l
        join b.item i
        where b.active = true
          and b.availableQty > 0
          and (:storeId is null or l.id = :storeId)
          and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
          and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
               or lower(i.name) like lower(concat('%', :q, '%'))
               or lower(l.storeName) like lower(concat('%', :q, '%')))
        group by l.id, l.storeCode, l.storeName, l.storeType, i.id, i.itemCode, i.name, i.itemGroup, i.uom
        order by l.storeName asc, i.name asc
        """)
    List<Object[]> aggregateStoreWiseStock(
        @Param("storeId") Long storeId,
        @Param("q") String q,
        @Param("itemGroup") String itemGroup
    );

    @Query("""
        select
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(case when l.storeType = 'CENTRAL' then b.availableQty * b.purchaseRate else 0 end), 0),
            coalesce(sum(case when l.storeType <> 'CENTRAL' then b.availableQty * b.purchaseRate else 0 end), 0),
            coalesce(sum(case when b.availableQty > 0 and b.expiryDate is not null and b.expiryDate <= :soonDate and b.expiryDate >= :today then 1 else 0 end), 0),
            coalesce(sum(case when b.availableQty > 0 and b.expiryDate is not null and b.expiryDate < :today then 1 else 0 end), 0)
        from StoreStockBatch b
        join b.storeLocation l
        where b.active = true and b.availableQty > 0
        """)
    List<Object[]> summarizeDashboardStock(
        @Param("today") LocalDate today,
        @Param("soonDate") LocalDate soonDate
    );

    @Query("""
        select coalesce(sum(b.availableQty), 0)
        from StoreStockBatch b
        where b.storeLocation.id = :storeId
          and b.item.id = :itemId
          and b.active = true
          and b.availableQty > 0
        """)
    Long sumAvailableQty(@Param("storeId") Long storeId, @Param("itemId") Long itemId);

    @Query("""
        select b from StoreStockBatch b
        join fetch b.storeLocation l
        join fetch b.item i
        where b.active = true
          and b.availableQty > 0
          and b.expiryDate is not null
          and b.expiryDate <= :cutoffDate
          and (:storeId is null or l.id = :storeId)
        order by b.expiryDate asc, l.storeName asc
        """)
    List<StoreStockBatch> findExpiringBatches(
        @Param("cutoffDate") LocalDate cutoffDate,
        @Param("storeId") Long storeId
    );
}
