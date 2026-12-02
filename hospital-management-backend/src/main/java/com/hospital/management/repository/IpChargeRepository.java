package com.hospital.management.repository;

import com.hospital.management.entity.IpCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
