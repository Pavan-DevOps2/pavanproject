package com.hospital.management.repository;

import com.hospital.management.entity.MedicineStockBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MedicineStockBatchRepository extends JpaRepository<MedicineStockBatch, Long> {

    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        where m.id = :medicineId
          and b.active = true
          and b.availableQty > 0
          and b.expiryDate >= :today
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
        where (:medicineId is null or m.id = :medicineId)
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
        group by b.medicine.id
        """)
    List<Object[]> sumAvailableNonExpiredByMedicine(@Param("today") LocalDate today);

    @Query("""
        select coalesce(sum(b.availableQty), 0)
        from MedicineStockBatch b
        where b.medicine.id = :medicineId
          and b.active = true
          and b.expiryDate >= :today
        """)
    Integer sumAvailableForMedicine(@Param("medicineId") Long medicineId, @Param("today") LocalDate today);

    @Query("""
        select b from MedicineStockBatch b
        join fetch b.medicine m
        left join fetch b.supplier s
        where b.active = true
          and b.availableQty > 0
          and b.expiryDate <= :cutoffDate
        order by b.expiryDate asc, m.name asc
        """)
    List<MedicineStockBatch> findExpiringOrExpired(@Param("cutoffDate") LocalDate cutoffDate);
}
