package com.hospital.management.repository;

import com.hospital.management.entity.RadiologyOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RadiologyOrderRepository extends JpaRepository<RadiologyOrder, Long> {
    @Query("select max(o.radOrderNo) from RadiologyOrder o where o.radOrderNo like concat(:prefix, '%')")
    Optional<String> findMaxOrderNoByPrefix(@Param("prefix") String prefix);

    boolean existsByRadOrderNo(String radOrderNo);

    @Query("select max(o.accessionNo) from RadiologyOrder o where o.accessionNo like concat(:prefix, '%')")
    Optional<String> findMaxAccessionNoByPrefix(@Param("prefix") String prefix);

    boolean existsByAccessionNo(String accessionNo);

    Optional<RadiologyOrder> findFirstByBillRefNoIgnoreCase(String billRefNo);

    @Query("select distinct o.opid from RadiologyOrder o where o.opid is not null and o.status <> 'CANCELLED'")
    List<String> findDistinctOpidsWithOrders();

    @Query("select distinct o.ipid from RadiologyOrder o where o.ipid is not null and o.status <> 'CANCELLED'")
    List<String> findDistinctIpidsWithOrders();

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        left join fetch o.consultation c
        left join fetch o.ipAdmission a
        where upper(o.ipid) = upper(:ipid)
        order by o.orderDateTime asc, o.id asc
        """)
    List<RadiologyOrder> findByIpidWithDetails(@Param("ipid") String ipid);

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        left join fetch p.addressRecord
        left join fetch o.consultation c
        left join fetch o.ipAdmission a
        where upper(o.opid) = upper(:opid)
        order by o.orderDateTime desc, o.id desc
        """)
    List<RadiologyOrder> findByOpidWithDetails(@Param("opid") String opid);

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        left join fetch p.addressRecord
        left join fetch o.consultation c
        left join fetch o.ipAdmission a
        where upper(o.opid) in :opids
        order by o.orderDateTime desc, o.id desc
        """)
    List<RadiologyOrder> findByOpidInWithDetails(@Param("opids") Collection<String> opids);

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        where upper(o.encounterType) = upper(:encounterType)
          and upper(o.billingStatus) = 'UNBILLED'
          and upper(o.status) <> 'CANCELLED'
          and (
            (:opid is not null and trim(:opid) <> '' and upper(o.opid) = upper(:opid))
            or (:ipid is not null and trim(:ipid) <> '' and upper(o.ipid) = upper(:ipid))
            or (:patientId is not null and p.id = :patientId)
          )
        order by o.orderDateTime desc, o.id desc
        """)
    List<RadiologyOrder> findUnbilledOrders(
        @Param("encounterType") String encounterType,
        @Param("opid") String opid,
        @Param("ipid") String ipid,
        @Param("patientId") Long patientId
    );

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        left join fetch o.consultation c
        left join fetch o.ipAdmission a
        where o.id = :id
        """)
    Optional<RadiologyOrder> findDetailedById(@Param("id") Long id);

    @Query("""
        select o from RadiologyOrder o
        join fetch o.patient p
        where (:encounterType is null or trim(:encounterType) = '' or upper(o.encounterType) = upper(:encounterType))
          and (:status is null or trim(:status) = '' or upper(o.status) = upper(:status))
          and (:priority is null or trim(:priority) = '' or upper(o.priority) = upper(:priority))
          and (:billingStatus is null or trim(:billingStatus) = '' or upper(o.billingStatus) = upper(:billingStatus))
          and (:fromDt is null or o.orderDateTime >= :fromDt)
          and (:toDt is null or o.orderDateTime <= :toDt)
          and (:q is null or trim(:q) = ''
               or lower(o.radOrderNo) like lower(concat('%', :q, '%'))
               or lower(o.accessionNo) like lower(concat('%', :q, '%'))
               or lower(o.pmrn) like lower(concat('%', :q, '%'))
               or lower(coalesce(o.opid, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(o.ipid, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.firstName, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.lastName, '')) like lower(concat('%', :q, '%'))
               or coalesce(p.mobileNumber, '') like concat('%', :q, '%'))
        order by case when upper(o.priority) = 'STAT' then 0 else 1 end asc, o.orderDateTime desc, o.id desc
        """)
    List<RadiologyOrder> search(
        @Param("encounterType") String encounterType,
        @Param("status") String status,
        @Param("priority") String priority,
        @Param("billingStatus") String billingStatus,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt,
        @Param("q") String q
    );
}
