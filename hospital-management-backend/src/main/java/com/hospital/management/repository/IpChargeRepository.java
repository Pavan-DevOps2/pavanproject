package com.hospital.management.repository;

import com.hospital.management.entity.IpCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface IpChargeRepository extends JpaRepository<IpCharge, Long> {
    @Query("""
        select c from IpCharge c
        left join fetch c.service
        where c.ipAdmission.id = :admissionId
        order by c.chargeDate desc, c.id desc
        """)
    List<IpCharge> findByAdmissionIdOrdered(@Param("admissionId") Long admissionId);

    @Query("""
        select c from IpCharge c
        where c.ipAdmission.id = :admissionId
          and c.cancelled = false
          and c.finalBillId is null
        order by c.chargeDate asc, c.id asc
        """)
    List<IpCharge> findActiveUnbilledByAdmissionId(@Param("admissionId") Long admissionId);

    @Query("""
        select c from IpCharge c
        where c.finalBillId = :finalBillId
        order by c.chargeDate asc, c.id asc
        """)
    List<IpCharge> findByFinalBillIdOrdered(@Param("finalBillId") Long finalBillId);

    @Query("""
        select c from IpCharge c
        join fetch c.ipAdmission a
        join fetch c.patient p
        left join fetch p.addressRecord
        left join fetch c.service s
        left join fetch s.category sc
        where (:fromDt is null or c.chargeDate >= :fromDt)
          and (:toDt is null or c.chargeDate <= :toDt)
        order by c.chargeDate desc, c.id desc
        """)
    List<IpCharge> findForBillingReport(
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );
}
