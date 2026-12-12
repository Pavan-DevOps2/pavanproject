package com.hospital.management.repository;

import com.hospital.management.entity.LabOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LabOrderRepository extends JpaRepository<LabOrder, Long> {
    @Query("select distinct o.opid from LabOrder o where o.encounterType = 'OP' and o.opid is not null")
    List<String> findDistinctOpidsWithOrders();

    @Query("select distinct o.ipid from LabOrder o where o.encounterType = 'IP' and o.ipid is not null")
    List<String> findDistinctIpidsWithOrders();
    @Query("select max(o.labOrderNo) from LabOrder o where o.labOrderNo like concat(:prefix, '%')")
    Optional<String> findMaxOrderNoByPrefix(@Param("prefix") String prefix);

    boolean existsByLabOrderNo(String labOrderNo);

    @Query("""
        select o from LabOrder o
        join fetch o.patient
        left join fetch o.consultation
        left join fetch o.ipAdmission
        where upper(o.ipid) = upper(:ipid)
        order by o.orderDateTime asc, o.id asc
        """)
    List<LabOrder> findByIpidWithDetails(@Param("ipid") String ipid);

    @Query("""
        select o from LabOrder o
        join fetch o.patient p
        left join fetch p.addressRecord
        left join fetch o.consultation
        left join fetch o.ipAdmission
        where upper(o.opid) = upper(:opid)
        order by o.orderDateTime desc, o.id desc
        """)
    List<LabOrder> findByOpidWithDetails(@Param("opid") String opid);

    @Query("""
        select o from LabOrder o
        join fetch o.patient p
        left join fetch p.addressRecord
        left join fetch o.consultation
        left join fetch o.ipAdmission
        where upper(o.opid) in :opids
        order by o.orderDateTime desc, o.id desc
        """)
    List<LabOrder> findByOpidInWithDetails(@Param("opids") Collection<String> opids);

    @Query("""
        select o from LabOrder o
        join fetch o.patient p
        where upper(o.encounterType) = upper(:encounterType)
          and upper(o.billingStatus) = 'UNBILLED'
          and (
            (:opid is not null and trim(:opid) <> '' and upper(o.opid) = upper(:opid))
            or (:ipid is not null and trim(:ipid) <> '' and upper(o.ipid) = upper(:ipid))
            or (:patientId is not null and p.id = :patientId)
          )
        order by o.orderDateTime desc, o.id desc
        """)
    List<LabOrder> findUnbilledOrders(
        @Param("encounterType") String encounterType,
        @Param("opid") String opid,
        @Param("ipid") String ipid,
        @Param("patientId") Long patientId
    );

    @Query("""
        select o from LabOrder o
        join fetch o.patient
        left join fetch o.consultation
        left join fetch o.ipAdmission
        where o.id = :id
        """)
    Optional<LabOrder> findDetailedById(@Param("id") Long id);

    @Query(
        value = """
            select o from LabOrder o
            join fetch o.patient p
            left join fetch o.consultation
            left join fetch o.ipAdmission
            where o.encounterType = :encounterType
              and (:status is null or o.status = :status)
              and (:priority is null or o.priority = :priority)
              and (:billingStatus is null or o.billingStatus = :billingStatus)
              and (:search is null
                   or lower(o.labOrderNo) like lower(concat('%', :search, '%'))
                   or lower(o.pmrn) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.opid, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.ipid, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.billRefNo, '')) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(o) from LabOrder o
            join o.patient p
            where o.encounterType = :encounterType
              and (:status is null or o.status = :status)
              and (:priority is null or o.priority = :priority)
              and (:billingStatus is null or o.billingStatus = :billingStatus)
              and (:search is null
                   or lower(o.labOrderNo) like lower(concat('%', :search, '%'))
                   or lower(o.pmrn) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.opid, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.ipid, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(o.billRefNo, '')) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """
    )
    Page<LabOrder> searchByEncounter(
        @Param("encounterType") String encounterType,
        @Param("search") String search,
        @Param("status") String status,
        @Param("priority") String priority,
        @Param("billingStatus") String billingStatus,
        Pageable pageable
    );
}
