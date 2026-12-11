package com.hospital.management.repository;

import com.hospital.management.entity.MrdBirthRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface MrdBirthRecordRepository extends JpaRepository<MrdBirthRecord, Long> {
    @Query("select count(b.id) from MrdBirthRecord b where (:patientSource = 'ALL' or coalesce(b.dataSource, 'ACTUAL') = :patientSource)")
    long countBySource(@Param("patientSource") String patientSource);

    @Query("""
        select count(b.id) from MrdBirthRecord b
        where (:patientSource = 'ALL' or coalesce(b.dataSource, 'ACTUAL') = :patientSource)
          and b.birthDateTime >= :fromDt and b.birthDateTime <= :toDt
        """)
    long countInPeriodBySource(
        @Param("patientSource") String patientSource,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );
    @Query(
        value = """
            select b from MrdBirthRecord b
            where (:patientSource = 'ALL' or coalesce(b.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(b.birthRegNo) like lower(concat('%', :q, '%'))
                   or lower(b.motherPmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(b.motherIpid, '')) like lower(concat('%', :q, '%'))
                   or lower(b.motherName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(b.babyName, '')) like lower(concat('%', :q, '%')))
            order by b.birthDateTime desc, b.id desc
            """,
        countQuery = """
            select count(b.id) from MrdBirthRecord b
            where (:patientSource = 'ALL' or coalesce(b.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(b.birthRegNo) like lower(concat('%', :q, '%'))
                   or lower(b.motherPmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(b.motherIpid, '')) like lower(concat('%', :q, '%'))
                   or lower(b.motherName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(b.babyName, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<MrdBirthRecord> search(
        @Param("q") String q,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );
}
