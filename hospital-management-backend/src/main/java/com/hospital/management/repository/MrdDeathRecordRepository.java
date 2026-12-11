package com.hospital.management.repository;

import com.hospital.management.entity.MrdDeathRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MrdDeathRecordRepository extends JpaRepository<MrdDeathRecord, Long> {
    boolean existsByIpAdmissionId(Long ipAdmissionId);

    @Query(
        value = """
            select d from MrdDeathRecord d
            where (:patientSource = 'ALL' or coalesce(d.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(d.deathRegNo) like lower(concat('%', :q, '%'))
                   or lower(d.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(d.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(d.patientName) like lower(concat('%', :q, '%'))
                   or lower(d.immediateCause) like lower(concat('%', :q, '%')))
            order by d.deathDateTime desc, d.id desc
            """,
        countQuery = """
            select count(d.id) from MrdDeathRecord d
            where (:patientSource = 'ALL' or coalesce(d.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(d.deathRegNo) like lower(concat('%', :q, '%'))
                   or lower(d.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(d.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(d.patientName) like lower(concat('%', :q, '%'))
                   or lower(d.immediateCause) like lower(concat('%', :q, '%')))
            """
    )
    Page<MrdDeathRecord> search(
        @Param("q") String q,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );
}
