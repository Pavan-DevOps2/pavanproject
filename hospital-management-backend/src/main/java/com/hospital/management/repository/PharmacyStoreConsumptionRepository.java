package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyStoreConsumption;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PharmacyStoreConsumptionRepository extends JpaRepository<PharmacyStoreConsumption, Long> {
    boolean existsByConsumptionNoIgnoreCase(String consumptionNo);

    @Query("select max(c.consumptionNo) from PharmacyStoreConsumption c where c.consumptionNo like concat(:prefix, '%')")
    Optional<String> findMaxConsumptionNoByPrefix(@Param("prefix") String prefix);

    @Query(
        value = """
            select c from PharmacyStoreConsumption c
            join fetch c.storeLocation l
            join fetch c.medicine m
            join fetch c.batch b
            where (:storeId is null or l.id = :storeId)
              and (:fromDt is null or c.consumedAt >= :fromDt)
              and (:toDt is null or c.consumedAt <= :toDt)
              and (:q = '' or lower(c.consumptionNo) like lower(concat('%', :q, '%'))
                   or lower(m.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(l.storeName) like lower(concat('%', :q, '%')))
            order by c.consumedAt desc, c.id desc
            """,
        countQuery = """
            select count(c.id) from PharmacyStoreConsumption c
            join c.storeLocation l
            join c.medicine m
            where (:storeId is null or l.id = :storeId)
              and (:fromDt is null or c.consumedAt >= :fromDt)
              and (:toDt is null or c.consumedAt <= :toDt)
              and (:q = '' or lower(c.consumptionNo) like lower(concat('%', :q, '%'))
                   or lower(m.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(l.storeName) like lower(concat('%', :q, '%')))
            """
    )
    Page<PharmacyStoreConsumption> search(
        @Param("storeId") Long storeId,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt,
        @Param("q") String q,
        Pageable pageable
    );

    @Query("""
        select
            l.id,
            l.storeCode,
            l.storeName,
            l.storeType,
            count(c.id),
            coalesce(sum(c.qty), 0),
            coalesce(sum(c.totalCost), 0),
            coalesce(sum(case when c.consumptionMode = 'PATIENT_BILLABLE' then c.totalCost else 0 end), 0),
            coalesce(sum(case when c.consumptionMode = 'FLOOR_STOCK' then c.totalCost else 0 end), 0)
        from PharmacyStoreConsumption c
        join c.storeLocation l
        where (:storeId is null or l.id = :storeId)
          and (:fromDt is null or c.consumedAt >= :fromDt)
          and (:toDt is null or c.consumedAt <= :toDt)
        group by l.id, l.storeCode, l.storeName, l.storeType
        order by coalesce(sum(c.totalCost), 0) desc
        """)
    List<Object[]> summarizeConsumptionByStore(
        @Param("storeId") Long storeId,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );

    @Query("""
        select
            m.id,
            m.itemCode,
            m.name,
            m.category,
            m.unitName,
            coalesce(sum(c.qty), 0),
            coalesce(sum(c.totalCost), 0)
        from PharmacyStoreConsumption c
        join c.storeLocation l
        join c.medicine m
        where (:storeId is null or l.id = :storeId)
          and (:fromDt is null or c.consumedAt >= :fromDt)
          and (:toDt is null or c.consumedAt <= :toDt)
        group by m.id, m.itemCode, m.name, m.category, m.unitName
        order by coalesce(sum(c.totalCost), 0) desc
        """)
    List<Object[]> summarizeConsumptionByMedicineAbc(
        @Param("storeId") Long storeId,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );
}
