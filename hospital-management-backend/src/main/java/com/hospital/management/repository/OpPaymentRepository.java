package com.hospital.management.repository;

import com.hospital.management.entity.OpPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OpPaymentRepository extends JpaRepository<OpPayment, Long> {
    @Query("select max(p.receiptNo) from OpPayment p where p.receiptNo like concat(:prefix, '%')")
    Optional<String> findMaxReceiptNoByPrefix(@Param("prefix") String prefix);

    List<OpPayment> findByOpBillIdOrderByIdAsc(Long opBillId);
}
