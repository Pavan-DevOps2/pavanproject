package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PharmacyPaymentRepository extends JpaRepository<PharmacyPayment, Long> {
    @Query("select max(p.receiptNo) from PharmacyPayment p where p.receiptNo like concat(:prefix, '%')")
    Optional<String> findMaxReceiptNoByPrefix(@Param("prefix") String prefix);

    boolean existsByReceiptNo(String receiptNo);

    @Query("""
        select p from PharmacyPayment p
        join fetch p.sale s
        where upper(p.ipid) = upper(:ipid)
        order by p.paidAt desc, p.id desc
        """)
    List<PharmacyPayment> findByIpidOrderByDesc(@Param("ipid") String ipid);

    List<PharmacyPayment> findBySaleIdOrderByPaidAtDescIdDesc(Long saleId);
}
