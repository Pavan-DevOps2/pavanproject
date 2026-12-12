package com.hospital.management.repository;

import com.hospital.management.entity.IpAdmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IpAdmissionRepository extends JpaRepository<IpAdmission, Long> {
    boolean existsByIpid(String ipid);

    boolean existsByPatientIdAndStatus(Long patientId, String status);

    List<IpAdmission> findByStatus(String status);

    @Query("select a from IpAdmission a join fetch a.patient where a.ipid = :ipid")
    Optional<IpAdmission> findByIpidWithPatient(@Param("ipid") String ipid);

    @Query("select max(a.ipid) from IpAdmission a where a.ipid like concat(:prefix, '%')")
    Optional<String> findMaxIpidByPrefix(@Param("prefix") String prefix);

    @Query("""
        select a from IpAdmission a
        where upper(a.status) <> 'CANCELLED'
          and (:patientSource = 'ALL' or coalesce(a.dataSource, 'ACTUAL') = :patientSource)
          and a.admitDateTime is not null
          and a.admitDateTime <= :toDt
          and (a.dischargeDateTime is null or a.dischargeDateTime >= :fromDt)
        """)
    List<IpAdmission> findOverlappingAdmissions(
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt,
        @Param("patientSource") String patientSource
    );

    @Query("""
        select a from IpAdmission a
        join fetch a.patient p
        left join fetch p.addressRecord
        where (:status is null or a.status = :status)
          and (:q = ''
               or lower(a.ipid) like lower(concat('%', :q, '%'))
               or lower(a.pmrn) like lower(concat('%', :q, '%'))
               or lower(a.opid) like lower(concat('%', :q, '%'))
               or lower(p.firstName) like lower(concat('%', :q, '%'))
               or lower(p.lastName) like lower(concat('%', :q, '%'))
               or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
               or a.mobileNumber like concat('%', :q, '%'))
        order by a.admitDateTime desc, a.id desc
        """)
    List<IpAdmission> search(@Param("q") String query, @Param("status") String status);

    @Query("""
        select a from IpAdmission a
        join fetch a.patient p
        left join fetch p.addressRecord
        where (:fromDateTime is null or a.admitDateTime >= :fromDateTime)
          and (:toDateTime is null or a.admitDateTime <= :toDateTime)
        order by a.admitDateTime desc, a.id desc
        """)
    List<IpAdmission> findForReport(
        @Param("fromDateTime") LocalDateTime fromDateTime,
        @Param("toDateTime") LocalDateTime toDateTime
    );
    @Query("""
        select count(a.id) from IpAdmission a
        where upper(a.status) = 'DISCHARGED'
          and a.dischargeDateTime >= :fromDt
          and a.dischargeDateTime < :toExclusive
          and (:wardName is null or upper(a.wardName) = upper(:wardName))
        """)
    long countDischargedInRange(
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toExclusive") LocalDateTime toExclusive,
        @Param("wardName") String wardName
    );

    @Query("""
        select a from IpAdmission a
        join fetch a.patient p
        where upper(a.status) = 'DISCHARGED'
          and (:fromDateTime is null or a.dischargeDateTime >= :fromDateTime)
          and (:toDateTime is null or a.dischargeDateTime <= :toDateTime)
        order by a.dischargeDateTime desc, a.id desc
        """)
    List<IpAdmission> findDischargedInRange(
        @Param("fromDateTime") LocalDateTime fromDateTime,
        @Param("toDateTime") LocalDateTime toDateTime
    );

    @Query("""
        select a from IpAdmission a
        join fetch a.patient p
        where upper(a.status) <> 'CANCELLED'
          and (upper(a.opid) in :opids or p.id in :patientIds)
        order by a.id desc
        """)
    List<IpAdmission> findNonCancelledByOpidsOrPatientIds(
        @Param("opids") Collection<String> opids,
        @Param("patientIds") Collection<Long> patientIds
    );
}
