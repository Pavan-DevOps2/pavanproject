package com.hospital.management.repository;

import com.hospital.management.entity.LabOrderTest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LabOrderTestRepository extends JpaRepository<LabOrderTest, Long> {
    @Query("select ot from LabOrderTest ot join fetch ot.labTest where ot.labOrder.id = :orderId order by ot.id asc")
    List<LabOrderTest> findByLabOrderIdOrdered(@Param("orderId") Long orderId);

    @Query("""
        select ot from LabOrderTest ot
        join fetch ot.labOrder o
        join fetch o.patient p
        join fetch ot.labTest t
        where ot.id = :id
        """)
    Optional<LabOrderTest> findDetailedById(@Param("id") Long id);

    @Query("""
        select ot from LabOrderTest ot
        join fetch ot.labOrder o
        join fetch o.patient p
        left join fetch p.addressRecord
        left join fetch o.consultation c
        left join fetch o.ipAdmission a
        left join fetch ot.labTest t
        where o.encounterType = :encounterType
          and (:fromDt is null or o.orderDateTime >= :fromDt)
          and (:toDt is null or o.orderDateTime <= :toDt)
        order by o.orderDateTime desc, ot.id desc
        """)
    List<LabOrderTest> findForLabReport(
        @Param("encounterType") String encounterType,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );

    @Query("""
        select ot.labTest.id, p.gender, c.dataSource, a.dataSource, p.dataSource, count(ot.id)
        from LabOrderTest ot
        join ot.labOrder o
        join o.patient p
        left join o.consultation c
        left join o.ipAdmission a
        where upper(o.encounterType) = upper(:encounterType)
          and o.orderDateTime >= :fromDt
          and o.orderDateTime < :toExclusive
        group by ot.labTest.id, p.gender, c.dataSource, a.dataSource, p.dataSource
        """)
    List<Object[]> countInRangeByTestGenderAndSource(
        @Param("encounterType") String encounterType,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toExclusive") LocalDateTime toExclusive
    );

    @Query("""
        select ot from LabOrderTest ot
        join fetch ot.labOrder o
        join fetch o.patient p
        join fetch ot.labTest t
        where (:encounterType is null or upper(o.encounterType) = upper(:encounterType))
          and (:fromDt is null or o.orderDateTime >= :fromDt)
          and (:toDt is null or o.orderDateTime <= :toDt)
        order by o.orderDateTime desc, ot.id asc
        """)
    List<LabOrderTest> findForDashboard(
        @Param("encounterType") String encounterType,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );
}
