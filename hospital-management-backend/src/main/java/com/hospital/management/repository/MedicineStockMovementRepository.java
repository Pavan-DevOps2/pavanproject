package com.hospital.management.repository;

import com.hospital.management.entity.MedicineStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicineStockMovementRepository extends JpaRepository<MedicineStockMovement, Long> {

    @Query("""
        select mv from MedicineStockMovement mv
        join fetch mv.medicine m
        join fetch mv.batch b
        left join fetch mv.storeLocation l
        where (:medicineId is null or m.id = :medicineId)
          and (:movementType is null or trim(:movementType) = '' or upper(mv.movementType) = upper(:movementType))
          and (:q is null or trim(:q) = ''
            or lower(m.name) like lower(concat('%', :q, '%'))
            or lower(b.batchNo) like lower(concat('%', :q, '%'))
            or lower(coalesce(mv.referenceCode, '')) like lower(concat('%', :q, '%')))
        order by mv.movedAt desc, mv.id desc
        """)
    List<MedicineStockMovement> search(
        @Param("medicineId") Long medicineId,
        @Param("movementType") String movementType,
        @Param("q") String q
    );

    @Query("""
        select mv from MedicineStockMovement mv
        join fetch mv.medicine m
        join fetch mv.batch b
        left join fetch mv.storeLocation l
        left join fetch mv.counterpartyStore cp
        where (:storeId is null or l.id = :storeId)
          and (:medicineId is null or m.id = :medicineId)
          and (:movementType is null or trim(:movementType) = '' or upper(mv.movementType) = upper(:movementType))
          and (:q is null or trim(:q) = ''
            or lower(m.itemCode) like lower(concat('%', :q, '%'))
            or lower(m.name) like lower(concat('%', :q, '%'))
            or lower(b.batchNo) like lower(concat('%', :q, '%'))
            or lower(coalesce(mv.referenceCode, '')) like lower(concat('%', :q, '%')))
        order by mv.movedAt desc, mv.id desc
        """)
    List<MedicineStockMovement> searchByStore(
        @Param("storeId") Long storeId,
        @Param("medicineId") Long medicineId,
        @Param("movementType") String movementType,
        @Param("q") String q
    );
}
