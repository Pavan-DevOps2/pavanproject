package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyIpAdvance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PharmacyIpAdvanceRepository extends JpaRepository<PharmacyIpAdvance, Long> {
    @Query("select max(a.receiptNo) from PharmacyIpAdvance a where a.receiptNo like concat(:prefix, '%')")
    Optional<String> findMaxReceiptNoByPrefix(@Param("prefix") String prefix);

    boolean existsByReceiptNo(String receiptNo);

    @Query("""
        select a from PharmacyIpAdvance a
        left join fetch a.patient p
        where upper(a.ipid) = upper(:ipid)
        order by a.receivedAt desc, a.id desc
        """)
    List<PharmacyIpAdvance> findByIpidOrderByDesc(@Param("ipid") String ipid);
}
