package com.hospital.management.repository;

import com.hospital.management.entity.MedicineStockBatch;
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

public interface MedicineStockBatchRepository extends JpaRepository<MedicineStockBatch, Long> {

    // Main Pharmacy OP/IP dispense FEFO: only Main Pharmacy pool (storeLocation null = legacy Main Pharmacy or storeType MAIN_PHARMACY)
    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        left join b.storeLocation l
        where m.id = :medicineId
          and b.active = true
          and b.availableQty > 0
          and b.expiryDate >= :today
          and (l is null or l.storeType = 'MAIN_PHARMACY')
        order by b.expiryDate asc, b.id asc
        """)
    List<MedicineStockBatch> findFefoAvailableBatches(
        @Param("medicineId") Long medicineId,
        @Param("today") LocalDate today
    );

    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        left join fetch b.storeLocation l
        where (:medicineId is null or m.id = :medicineId)
          and (l is null or l.storeType = 'MAIN_PHARMACY')
          and (:q is null or trim(:q) = ''
            or lower(m.itemCode) like lower(concat('%', :q, '%'))
            or lower(m.name) like lower(concat('%', :q, '%'))
            or lower(coalesce(m.genericName, '')) like lower(concat('%', :q, '%'))
            or lower(b.batchNo) like lower(concat('%', :q, '%'))
            or lower(coalesce(b.invoiceNo, '')) like lower(concat('%', :q, '%')))
          and (:inStockOnly = false or b.availableQty > 0)
        order by b.expiryDate asc, m.name asc, b.id desc
        """)
    List<MedicineStockBatch> searchBatches(
        @Param("medicineId") Long medicineId,
        @Param("q") String q,
        @Param("inStockOnly") boolean inStockOnly
    );

    @Query("""
        select b.medicine.id, coalesce(sum(case when b.active = true and b.expiryDate >= :today then b.availableQty else 0 end), 0)
        from MedicineStockBatch b
        left join b.storeLocation l
        where (l is null or l.storeType = 'MAIN_PHARMACY')
        group by b.medicine.id
        """)
    List<Object[]> sumAvailableNonExpiredByMedicine(@Param("today") LocalDate today);

    @Query("""
        select coalesce(sum(b.availableQty), 0)
        from MedicineStockBatch b
        left join b.storeLocation l
        where b.medicine.id = :medicineId
          and b.active = true
          and b.expiryDate >= :today
          and (l is null or l.storeType = 'MAIN_PHARMACY')
        """)
    Integer sumAvailableForMedicine(@Param("medicineId") Long medicineId, @Param("today") LocalDate today);

    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        left join b.storeLocation l
        where b.active = true
          and b.availableQty > 0
          and b.expiryDate <= :cutoffDate
          and (l is null or l.storeType = 'MAIN_PHARMACY')
        order by b.expiryDate asc, m.name asc
        """)
    List<MedicineStockBatch> findExpiringOrExpired(@Param("cutoffDate") LocalDate cutoffDate);

    // ---- Pharmacy Multi-Location Store Queries ----

    List<MedicineStockBatch> findByStoreLocationIsNull();

    Optional<MedicineStockBatch> findFirstByStoreLocationIdAndMedicineIdAndBatchNoIgnoreCaseAndActiveTrue(
        Long storeLocationId,
        Long medicineId,
        String batchNo
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from MedicineStockBatch b where b.id = :id")
    Optional<MedicineStockBatch> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from MedicineStockBatch b
        left join b.storeLocation l
        where (l.id = :storeId or (:includeNull = true and l is null))
          and b.medicine.id = :medicineId
          and b.active = true
          and b.availableQty > 0
          and b.expiryDate >= :today
        order by b.expiryDate asc, b.id asc
        """)
    List<MedicineStockBatch> findAvailableBatchesInStoreFefoForUpdate(
        @Param("storeId") Long storeId,
        @Param("includeNull") boolean includeNull,
        @Param("medicineId") Long medicineId,
        @Param("today") LocalDate today
    );

    @Query("""
        select coalesce(sum(b.availableQty), 0)
        from MedicineStockBatch b
        left join b.storeLocation l
        where (l.id = :storeId or (:includeNull = true and l is null))
          and b.medicine.id = :medicineId
          and b.active = true
          and b.availableQty > 0
        """)
    Long sumAvailableQtyInStore(
        @Param("storeId") Long storeId,
        @Param("includeNull") boolean includeNull,
        @Param("medicineId") Long medicineId
    );

    @Query(
        value = """
            select b from MedicineStockBatch b
            join fetch b.medicine m
            left join fetch b.supplier s
            left join fetch b.storeLocation l
            where (:storeId is null or l.id = :storeId)
              and (:medicineId is null or m.id = :medicineId)
              and (:inStockOnly = false or b.availableQty > 0)
              and (:q = '' or lower(m.itemCode) like lower(concat('%', :q, '%'))
                   or lower(m.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.genericName, '')) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%'))
                   or lower(coalesce(l.storeName, '')) like lower(concat('%', :q, '%')))
            order by b.expiryDate asc, b.id desc
            """,
        countQuery = """
            select count(b.id) from MedicineStockBatch b
            join b.medicine m
            left join b.storeLocation l
            where (:storeId is null or l.id = :storeId)
              and (:medicineId is null or m.id = :medicineId)
              and (:inStockOnly = false or b.availableQty > 0)
              and (:q = '' or lower(m.itemCode) like lower(concat('%', :q, '%'))
                   or lower(m.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.genericName, '')) like lower(concat('%', :q, '%'))
                   or lower(b.batchNo) like lower(concat('%', :q, '%'))
                   or lower(coalesce(l.storeName, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<MedicineStockBatch> searchStoreBatches(
        @Param("storeId") Long storeId,
        @Param("medicineId") Long medicineId,
        @Param("q") String q,
        @Param("inStockOnly") boolean inStockOnly,
        Pageable pageable
    );

    @Query("""
        select
            m.id,
            m.itemCode,
            m.name,
            m.category,
            m.unitName,
            m.reorderLevel,
            coalesce(sum(case when l is null or l.storeType = 'MAIN_PHARMACY' then b.availableQty else 0 end), 0),
            coalesce(sum(case when l is not null and l.storeType = 'WARD' then b.availableQty else 0 end), 0),
            coalesce(sum(case when l is not null and l.storeType not in ('MAIN_PHARMACY', 'WARD') then b.availableQty else 0 end), 0),
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(b.availableQty * b.mrp), 0),
            min(case when b.availableQty > 0 then b.expiryDate else null end)
        from MedicineMaster m
        left join MedicineStockBatch b on b.medicine = m and b.active = true and b.availableQty > 0
        left join b.storeLocation l
        where m.active = true
          and (:category is null or :category = '' or upper(m.category) = upper(:category))
          and (:q = '' or lower(m.itemCode) like lower(concat('%', :q, '%'))
               or lower(m.name) like lower(concat('%', :q, '%'))
               or lower(coalesce(m.genericName, '')) like lower(concat('%', :q, '%')))
        group by m.id, m.itemCode, m.name, m.category, m.unitName, m.reorderLevel
        order by m.name asc, m.id asc
        """)
    List<Object[]> aggregateTotalHospitalMedicineStock(
        @Param("q") String q,
        @Param("category") String category
    );

    @Query("""
        select
            l.id,
            l.storeCode,
            l.storeName,
            l.storeType,
            m.id,
            m.itemCode,
            m.name,
            m.category,
            m.unitName,
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(b.availableQty * b.mrp), 0),
            min(case when b.availableQty > 0 then b.expiryDate else null end)
        from MedicineStockBatch b
        join b.storeLocation l
        join b.medicine m
        where b.active = true
          and b.availableQty > 0
          and (:storeId is null or l.id = :storeId)
          and (:category is null or :category = '' or upper(m.category) = upper(:category))
          and (:q = '' or lower(m.itemCode) like lower(concat('%', :q, '%'))
               or lower(m.name) like lower(concat('%', :q, '%'))
               or lower(l.storeName) like lower(concat('%', :q, '%')))
        group by l.id, l.storeCode, l.storeName, l.storeType, m.id, m.itemCode, m.name, m.category, m.unitName
        order by l.storeName asc, m.name asc
        """)
    List<Object[]> aggregateStoreWiseMedicineStock(
        @Param("storeId") Long storeId,
        @Param("q") String q,
        @Param("category") String category
    );

    @Query("""
        select
            coalesce(sum(b.availableQty), 0),
            coalesce(sum(b.availableQty * b.purchaseRate), 0),
            coalesce(sum(case when l is null or l.storeType = 'MAIN_PHARMACY' then b.availableQty * b.purchaseRate else 0 end), 0),
            coalesce(sum(case when l is not null and l.storeType <> 'MAIN_PHARMACY' then b.availableQty * b.purchaseRate else 0 end), 0),
            coalesce(sum(case when b.availableQty > 0 and b.expiryDate <= :soonDate and b.expiryDate >= :today then 1 else 0 end), 0),
            coalesce(sum(case when b.availableQty > 0 and b.expiryDate < :today then 1 else 0 end), 0)
        from MedicineStockBatch b
        left join b.storeLocation l
        where b.active = true and b.availableQty > 0
        """)
    List<Object[]> summarizePharmacyStoreDashboardStock(
        @Param("today") LocalDate today,
        @Param("soonDate") LocalDate soonDate
    );

    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        left join fetch b.storeLocation l
        where b.active = true
          and b.availableQty > 0
          and b.expiryDate <= :cutoffDate
          and (:storeId is null or l.id = :storeId)
        order by b.expiryDate asc, m.name asc
        """)
    List<MedicineStockBatch> findExpiringBatchesInStore(
        @Param("cutoffDate") LocalDate cutoffDate,
        @Param("storeId") Long storeId
    );
}
