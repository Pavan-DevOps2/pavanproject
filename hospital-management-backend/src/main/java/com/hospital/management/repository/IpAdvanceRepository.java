package com.hospital.management.repository;

import com.hospital.management.entity.IpAdvance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IpAdvanceRepository extends JpaRepository<IpAdvance, Long> {
    @Query("select max(a.receiptNo) from IpAdvance a where a.receiptNo like concat(:prefix, '%')")
    Optional<String> findMaxReceiptNoByPrefix(@Param("prefix") String prefix);

    List<IpAdvance> findByIpAdmissionIdOrderByReceivedAtDescIdDesc(Long admissionId);
}
