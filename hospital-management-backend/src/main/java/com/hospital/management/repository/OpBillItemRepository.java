package com.hospital.management.repository;

import com.hospital.management.entity.OpBillItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OpBillItemRepository extends JpaRepository<OpBillItem, Long> {
    @Query("select i from OpBillItem i left join fetch i.service where i.opBill.id = :billId order by i.id asc")
    List<OpBillItem> findByOpBillIdOrdered(@Param("billId") Long billId);
}
