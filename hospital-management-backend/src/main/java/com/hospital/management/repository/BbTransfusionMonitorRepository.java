package com.hospital.management.repository;

import com.hospital.management.entity.BbTransfusionMonitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbTransfusionMonitorRepository extends JpaRepository<BbTransfusionMonitor, Long> {
    @Query("select max(t.transfusionCode) from BbTransfusionMonitor t where t.transfusionCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByTransfusionCode(String transfusionCode);

    @Query("""
        select t from BbTransfusionMonitor t
        join fetch t.bloodIssue i
        join fetch i.bloodRequest r
        join fetch i.componentUnit u
        where upper(r.ipid) = upper(:ipid)
        order by t.transfusionStartTime asc, t.id asc
        """)
    List<BbTransfusionMonitor> findByIpidOrderByIdAsc(@Param("ipid") String ipid);

    @Query("""
        select t from BbTransfusionMonitor t
        join fetch t.bloodIssue i
        join fetch i.bloodRequest r
        join fetch i.componentUnit u
        where (:query is null or trim(:query) = ''
               or lower(t.transfusionCode) like lower(concat('%', :query, '%'))
               or lower(i.issueCode) like lower(concat('%', :query, '%'))
               or lower(r.patientName) like lower(concat('%', :query, '%'))
               or lower(u.componentBagNumber) like lower(concat('%', :query, '%')))
        order by t.id desc
        """)
    List<BbTransfusionMonitor> search(@Param("query") String query);
}
