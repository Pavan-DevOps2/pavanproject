package com.hospital.management.repository;

import com.hospital.management.entity.OtSurgeryCase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OtSurgeryCaseRepository extends JpaRepository<OtSurgeryCase, Long> {

    @Query("""
        select c from OtSurgeryCase c
        join fetch c.patient p
        left join fetch c.ipAdmission adm
        left join fetch c.consultation con
        left join fetch c.procedure proc
        left join fetch c.otRoom rm
        where c.id = :id
        """)
    Optional<OtSurgeryCase> findDetailedById(@Param("id") Long id);

    @Query("""
        select c from OtSurgeryCase c
        join fetch c.patient p
        left join fetch c.ipAdmission adm
        left join fetch c.procedure proc
        left join fetch c.otRoom rm
        where c.ipid = :ipid
        order by c.scheduledStart desc, c.id desc
        """)
    List<OtSurgeryCase> findByIpidDetailed(@Param("ipid") String ipid);

    @Query("select max(c.otCaseNo) from OtSurgeryCase c where c.otCaseNo like concat(:prefix, '%')")
    Optional<String> findMaxCaseNoByPrefix(@Param("prefix") String prefix);

    boolean existsByOtCaseNo(String otCaseNo);

    @Query("""
        select c from OtSurgeryCase c
        where c.otRoom.id = :roomId
          and c.id <> :excludeCaseId
          and c.status not in ('CANCELLED', 'POSTPONED', 'TRANSFERRED_TO_WARD', 'SURGERY_COMPLETED', 'RECOVERY_PACU')
          and c.scheduledStart is not null
          and c.scheduledEnd is not null
          and c.scheduledStart < :windowEnd
          and c.scheduledEnd > :windowStart
        """)
    List<OtSurgeryCase> findOverlappingRoomCases(
        @Param("roomId") Long roomId,
        @Param("excludeCaseId") Long excludeCaseId,
        @Param("windowStart") LocalDateTime windowStart,
        @Param("windowEnd") LocalDateTime windowEnd
    );

    @Query("""
        select c from OtSurgeryCase c
        where c.id <> :excludeCaseId
          and c.status not in ('CANCELLED', 'POSTPONED')
          and c.scheduledStart is not null
          and c.scheduledEnd is not null
          and c.scheduledStart < :windowEnd
          and c.scheduledEnd > :windowStart
          and lower(c.primarySurgeon) = lower(:surgeon)
        """)
    List<OtSurgeryCase> findOverlappingSurgeonCases(
        @Param("surgeon") String surgeon,
        @Param("excludeCaseId") Long excludeCaseId,
        @Param("windowStart") LocalDateTime windowStart,
        @Param("windowEnd") LocalDateTime windowEnd
    );

    @Query("""
        select c from OtSurgeryCase c
        join fetch c.patient p
        left join fetch c.ipAdmission adm
        left join fetch c.procedure proc
        left join fetch c.otRoom rm
        where (:fromDate is null or c.scheduledDate >= :fromDate)
          and (:toDate is null or c.scheduledDate <= :toDate)
          and (:roomId is null or rm.id = :roomId)
          and (:status is null or trim(:status) = '' or upper(c.status) = upper(:status))
          and (:encounterType is null or trim(:encounterType) = '' or upper(c.encounterType) = upper(:encounterType))
          and (:patientSource = 'ALL' or coalesce(c.dataSource, 'ACTUAL') = :patientSource)
          and (:q is null or trim(:q) = ''
               or lower(c.otCaseNo) like lower(concat('%', :q, '%'))
               or lower(c.pmrn) like lower(concat('%', :q, '%'))
               or lower(coalesce(c.ipid, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(c.opid, '')) like lower(concat('%', :q, '%'))
               or lower(c.procedureName) like lower(concat('%', :q, '%'))
               or lower(c.primarySurgeon) like lower(concat('%', :q, '%'))
               or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%')))
        order by coalesce(c.scheduledStart, c.createdAt) desc, c.id desc
        """)
    List<OtSurgeryCase> searchCases(
        @Param("q") String q,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("roomId") Long roomId,
        @Param("status") String status,
        @Param("encounterType") String encounterType,
        @Param("patientSource") String patientSource
    );

    @Query(
        value = """
            select c from OtSurgeryCase c
            join fetch c.patient p
            left join fetch c.ipAdmission adm
            left join fetch c.procedure proc
            left join fetch c.otRoom rm
            where (:fromDate is null or c.scheduledDate >= :fromDate)
              and (:toDate is null or c.scheduledDate <= :toDate)
              and (:roomId is null or rm.id = :roomId)
              and (:status is null or trim(:status) = '' or upper(c.status) = upper(:status))
              and (:encounterType is null or trim(:encounterType) = '' or upper(c.encounterType) = upper(:encounterType))
              and (:patientSource = 'ALL' or coalesce(c.dataSource, 'ACTUAL') = :patientSource)
              and (:q is null or trim(:q) = ''
                   or lower(c.otCaseNo) like lower(concat('%', :q, '%'))
                   or lower(c.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(c.procedureName) like lower(concat('%', :q, '%'))
                   or lower(c.primarySurgeon) like lower(concat('%', :q, '%'))
                   or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%')))
            """,
        countQuery = """
            select count(c) from OtSurgeryCase c
            join c.patient p
            left join c.otRoom rm
            where (:fromDate is null or c.scheduledDate >= :fromDate)
              and (:toDate is null or c.scheduledDate <= :toDate)
              and (:roomId is null or rm.id = :roomId)
              and (:status is null or trim(:status) = '' or upper(c.status) = upper(:status))
              and (:encounterType is null or trim(:encounterType) = '' or upper(c.encounterType) = upper(:encounterType))
              and (:patientSource = 'ALL' or coalesce(c.dataSource, 'ACTUAL') = :patientSource)
              and (:q is null or trim(:q) = ''
                   or lower(c.otCaseNo) like lower(concat('%', :q, '%'))
                   or lower(c.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(c.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(c.procedureName) like lower(concat('%', :q, '%'))
                   or lower(c.primarySurgeon) like lower(concat('%', :q, '%'))
                   or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%')))
            """
    )
    Page<OtSurgeryCase> searchCasesPage(
        @Param("q") String q,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("roomId") Long roomId,
        @Param("status") String status,
        @Param("encounterType") String encounterType,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );
}
