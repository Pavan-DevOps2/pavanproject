package com.hospital.management.repository;

import com.hospital.management.entity.BbBloodIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BbBloodIssueRepository extends JpaRepository<BbBloodIssue, Long> {
    @Query("select max(i.issueCode) from BbBloodIssue i where i.issueCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByIssueCode(String issueCode);

    @Query("""
        select i from BbBloodIssue i
        join fetch i.bloodRequest r
        left join fetch r.ipAdmission a
        join fetch i.componentUnit u
        left join fetch i.crossmatch xm
        where upper(r.ipid) = upper(:ipid)
        order by i.issueDateTime asc, i.id asc
        """)
    List<BbBloodIssue> findByIpidOrderByIssueDateTimeAsc(@Param("ipid") String ipid);

    @Query("""
        select i from BbBloodIssue i
        join fetch i.bloodRequest r
        left join fetch r.ipAdmission a
        join fetch i.componentUnit u
        left join fetch i.crossmatch xm
        where i.id = :id
        """)
    Optional<BbBloodIssue> findDetailedById(@Param("id") Long id);

    @Query("""
        select i from BbBloodIssue i
        join fetch i.bloodRequest r
        left join fetch r.ipAdmission a
        join fetch i.componentUnit u
        left join fetch i.crossmatch xm
        where (:query is null or trim(:query) = ''
               or lower(i.issueCode) like lower(concat('%', :query, '%'))
               or lower(r.requestCode) like lower(concat('%', :query, '%'))
               or lower(u.componentBagNumber) like lower(concat('%', :query, '%'))
               or lower(r.patientName) like lower(concat('%', :query, '%'))
               or lower(coalesce(r.ipid, '')) like lower(concat('%', :query, '%'))
               or lower(coalesce(r.pmrn, '')) like lower(concat('%', :query, '%')))
          and (:status is null or upper(:status) = 'ALL' or upper(i.issueStatus) = upper(:status))
        order by i.issueDateTime desc, i.id desc
        """)
    List<BbBloodIssue> search(
        @Param("query") String query,
        @Param("status") String status
    );

    long countByIssueDateTimeBetween(LocalDateTime from, LocalDateTime to);
}
