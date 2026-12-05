package com.hospital.management.repository;

import com.hospital.management.entity.IpServiceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IpServiceOrderRepository extends JpaRepository<IpServiceOrder, Long> {
    @Query("select max(s.orderCode) from IpServiceOrder s where s.orderCode like concat(:prefix, '%')")
    Optional<String> findMaxOrderCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByOrderCode(String orderCode);

    @Query("""
        select s from IpServiceOrder s
        join fetch s.ipAdmission a
        join fetch a.patient p
        left join fetch s.service svc
        where (:ipid is null or trim(:ipid) = '' or upper(s.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(s.status) = upper(:status))
        order by s.scheduledAt desc, s.id desc
        """)
    List<IpServiceOrder> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );
}
