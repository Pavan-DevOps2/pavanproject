package com.hospital.management.repository;

import com.hospital.management.entity.IpDietOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IpDietOrderRepository extends JpaRepository<IpDietOrder, Long> {
    List<IpDietOrder> findByIpidInAndStatusIgnoreCaseOrderByStartDateTimeDescIdDesc(Collection<String> ipids, String status);
    @Query("select max(d.dietCode) from IpDietOrder d where d.dietCode like concat(:prefix, '%')")
    Optional<String> findMaxDietCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByDietCode(String dietCode);

    @Query("""
        select d from IpDietOrder d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where (:ipid is null or trim(:ipid) = '' or upper(d.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(d.status) = upper(:status))
        order by d.startDateTime desc, d.id desc
        """)
    List<IpDietOrder> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );

    List<IpDietOrder> findByIpAdmissionIdAndStatusIgnoreCase(Long admissionId, String status);
}
