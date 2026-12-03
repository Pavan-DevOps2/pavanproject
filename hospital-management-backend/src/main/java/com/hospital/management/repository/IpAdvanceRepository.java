package com.hospital.management.repository;

import com.hospital.management.entity.IpAdvance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IpAdvanceRepository extends JpaRepository<IpAdvance, Long> {
    @Query("select max(a.receiptNo) from IpAdvance a where a.receiptNo like concat(:prefix, '%')")
    Optional<String> findMaxReceiptNoByPrefix(@Param("prefix") String prefix);

    List<IpAdvance> findByIpAdmissionIdOrderByReceivedAtDescIdDesc(Long admissionId);

    @Query("""
        select adv from IpAdvance adv
        join fetch adv.ipAdmission a
        join fetch adv.patient p
        left join fetch p.addressRecord
        where (:fromDt is null or adv.receivedAt >= :fromDt)
          and (:toDt is null or adv.receivedAt <= :toDt)
        order by adv.receivedAt desc, adv.id desc
        """)
    List<IpAdvance> findForBillingReport(
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );
}
