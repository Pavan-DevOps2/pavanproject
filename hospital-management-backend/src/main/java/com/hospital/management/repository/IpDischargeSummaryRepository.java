package com.hospital.management.repository;

import com.hospital.management.entity.IpDischargeSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IpDischargeSummaryRepository extends JpaRepository<IpDischargeSummary, Long> {
    @Query("select max(d.summaryCode) from IpDischargeSummary d where d.summaryCode like concat(:prefix, '%')")
    Optional<String> findMaxSummaryCodeByPrefix(@Param("prefix") String prefix);

    boolean existsBySummaryCode(String summaryCode);

    @Query("""
        select d from IpDischargeSummary d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where upper(d.ipid) = upper(:ipid)
        """)
    Optional<IpDischargeSummary> findByIpidWithAdmission(@Param("ipid") String ipid);

    @Query("""
        select d from IpDischargeSummary d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where (:query is null or trim(:query) = ''
               or lower(d.summaryCode) like lower(concat('%', :query, '%'))
               or lower(d.ipid) like lower(concat('%', :query, '%'))
               or lower(d.pmrn) like lower(concat('%', :query, '%'))
               or lower(p.firstName) like lower(concat('%', :query, '%'))
               or lower(p.lastName) like lower(concat('%', :query, '%'))
               or lower(a.doctor) like lower(concat('%', :query, '%')))
          and (:status is null or upper(:status) = 'ALL' or upper(d.status) = upper(:status))
        order by d.updatedAt desc, d.id desc
        """)
    List<IpDischargeSummary> search(
        @Param("query") String query,
        @Param("status") String status
    );
}
