package com.hospital.management.repository;

import com.hospital.management.entity.OpBillItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface OpBillItemRepository extends JpaRepository<OpBillItem, Long> {
    @Query("select i from OpBillItem i left join fetch i.service where i.opBill.id = :billId order by i.id asc")
    List<OpBillItem> findByOpBillIdOrdered(@Param("billId") Long billId);

    @Query("""
        select i from OpBillItem i
        join fetch i.opBill b
        join fetch b.patient p
        left join fetch p.addressRecord
        left join fetch b.consultation c
        left join fetch i.service s
        left join fetch s.category sc
        where (:fromDate is null or b.billDate >= :fromDate)
          and (:toDate is null or b.billDate <= :toDate)
        order by b.billDate desc, b.id desc, i.id asc
        """)
    List<OpBillItem> findForBillingReport(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate
    );
}
