package com.hospital.management.repository;

import com.hospital.management.entity.PharmacySale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PharmacySaleRepository extends JpaRepository<PharmacySale, Long> {
    @Query("select max(s.billNo) from PharmacySale s where s.billNo like concat(:prefix, '%')")
    Optional<String> findMaxBillNoByPrefix(@Param("prefix") String prefix);

    boolean existsByBillNo(String billNo);

    @Query("""
        select s from PharmacySale s
        left join fetch s.patient p
        where (:q is null or trim(:q) = ''
            or lower(s.billNo) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.pmrn, '')) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.opid, '')) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.ipid, '')) like lower(concat('%', :q, '%'))
            or lower(coalesce(s.customerName, '')) like lower(concat('%', :q, '%'))
            or coalesce(s.customerMobile, '') like concat('%', :q, '%'))
          and (:encounterType is null or trim(:encounterType) = '' or upper(s.encounterType) = upper(:encounterType))
          and (:status is null or trim(:status) = '' or upper(s.status) = upper(:status))
          and (:fromDate is null or s.billDate >= :fromDate)
          and (:toDate is null or s.billDate <= :toDate)
        order by s.billDate desc, s.id desc
        """)
    List<PharmacySale> search(
        @Param("q") String q,
        @Param("encounterType") String encounterType,
        @Param("status") String status,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate
    );

    @Query("""
        select s from PharmacySale s
        left join fetch s.patient p
        where upper(s.opid) = upper(:opid)
        order by s.billDate desc, s.id desc
        """)
    List<PharmacySale> findByOpidOrderByDesc(@Param("opid") String opid);

    @Query("""
        select s from PharmacySale s
        left join fetch s.patient p
        where upper(s.ipid) = upper(:ipid)
        order by s.billDate desc, s.id desc
        """)
    List<PharmacySale> findByIpidOrderByDesc(@Param("ipid") String ipid);

    @Query("""
        select s from PharmacySale s
        where upper(s.ipid) = upper(:ipid)
          and s.dueAmount > 0
          and upper(s.status) not in ('CANCELLED', 'RETURNED')
        order by s.billDate asc, s.id asc
        """)
    List<PharmacySale> findOpenDueByIpidOrderByAsc(@Param("ipid") String ipid);
}
