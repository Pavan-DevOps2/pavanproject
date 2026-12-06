package com.hospital.management.repository;

import com.hospital.management.entity.MedicationOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicationOrderRepository extends JpaRepository<MedicationOrder, Long> {
    @Query("select max(m.orderCode) from MedicationOrder m where m.orderCode like concat(:prefix, '%')")
    Optional<String> findMaxOrderCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByOrderCode(String orderCode);

    @Query("""
        select m from MedicationOrder m
        join fetch m.ipAdmission a
        join fetch a.patient pt
        where (:ipid is null or trim(:ipid) = '' or upper(m.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(m.status) = upper(:status))
        order by m.id desc
        """)
    List<MedicationOrder> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );
}
