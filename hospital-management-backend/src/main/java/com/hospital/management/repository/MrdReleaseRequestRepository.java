package com.hospital.management.repository;

import com.hospital.management.entity.MrdReleaseRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MrdReleaseRequestRepository extends JpaRepository<MrdReleaseRequest, Long> {
    @Query("""
        select count(r.id) from MrdReleaseRequest r
        where (:patientSource = 'ALL' or coalesce(r.dataSource, 'ACTUAL') = :patientSource)
          and upper(coalesce(r.status, '')) in ('REQUESTED', 'APPROVED')
        """)
    long countPendingBySource(@Param("patientSource") String patientSource);
    @Query(
        value = """
            select r from MrdReleaseRequest r
            where (:status is null or :status = '' or upper(r.status) = upper(:status))
              and (:patientSource = 'ALL' or coalesce(r.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(r.requestNo) like lower(concat('%', :q, '%'))
                   or lower(r.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(r.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(r.patientName) like lower(concat('%', :q, '%'))
                   or lower(r.requesterName) like lower(concat('%', :q, '%')))
            order by r.createdAt desc, r.id desc
            """,
        countQuery = """
            select count(r.id) from MrdReleaseRequest r
            where (:status is null or :status = '' or upper(r.status) = upper(:status))
              and (:patientSource = 'ALL' or coalesce(r.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(r.requestNo) like lower(concat('%', :q, '%'))
                   or lower(r.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(r.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(r.patientName) like lower(concat('%', :q, '%'))
                   or lower(r.requesterName) like lower(concat('%', :q, '%')))
            """
    )
    Page<MrdReleaseRequest> search(
        @Param("q") String q,
        @Param("status") String status,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );
}
