package com.hospital.management.repository;

import com.hospital.management.entity.MrdMlcRegister;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface MrdMlcRegisterRepository extends JpaRepository<MrdMlcRegister, Long> {
    Optional<MrdMlcRegister> findByMlcRegisterNoIgnoreCase(String mlcRegisterNo);

    @Query("""
        select count(m.id) from MrdMlcRegister m
        where (:patientSource = 'ALL' or coalesce(m.dataSource, 'ACTUAL') = :patientSource)
          and upper(coalesce(m.status, '')) <> 'CLOSED'
        """)
    long countOpenBySource(@Param("patientSource") String patientSource);

    @Query("""
        select count(m.id) from MrdMlcRegister m
        where (:patientSource = 'ALL' or coalesce(m.dataSource, 'ACTUAL') = :patientSource)
          and m.createdAt >= :fromDt and m.createdAt <= :toDt
        """)
    long countInPeriodBySource(
        @Param("patientSource") String patientSource,
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt
    );

    @Query(
        value = """
            select m from MrdMlcRegister m
            where (:status is null or :status = '' or upper(m.status) = upper(:status))
              and (:patientSource = 'ALL' or coalesce(m.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(m.mlcRegisterNo) like lower(concat('%', :q, '%'))
                   or lower(m.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.mlcNumber, '')) like lower(concat('%', :q, '%'))
                   or lower(m.patientName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.policeStation, '')) like lower(concat('%', :q, '%')))
            order by m.createdAt desc, m.id desc
            """,
        countQuery = """
            select count(m.id) from MrdMlcRegister m
            where (:status is null or :status = '' or upper(m.status) = upper(:status))
              and (:patientSource = 'ALL' or coalesce(m.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(m.mlcRegisterNo) like lower(concat('%', :q, '%'))
                   or lower(m.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.mlcNumber, '')) like lower(concat('%', :q, '%'))
                   or lower(m.patientName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.policeStation, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<MrdMlcRegister> search(
        @Param("q") String q,
        @Param("status") String status,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );
}
