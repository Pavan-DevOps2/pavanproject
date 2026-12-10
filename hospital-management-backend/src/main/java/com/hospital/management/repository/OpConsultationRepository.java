package com.hospital.management.repository;

import com.hospital.management.dto.OpDashboardRow;
import com.hospital.management.entity.OpConsultation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OpConsultationRepository extends JpaRepository<OpConsultation, Long> {
    boolean existsByOpid(String opid);

    Optional<OpConsultation> findByOpid(String opid);

    @Query("select c from OpConsultation c join fetch c.patient p where upper(c.opid) = upper(:opid)")
    Optional<OpConsultation> findByOpidWithPatient(@Param("opid") String opid);

    long countByPatientId(Long patientId);

    List<OpConsultation> findByPatientIdOrderByCreatedAtDescIdDesc(Long patientId);

    List<OpConsultation> findByPatientIdInOrderByCreatedAtDescIdDesc(Collection<Long> patientIds);

    @Query("select max(c.opid) from OpConsultation c where c.opid like concat(:prefix, '%')")
    Optional<String> findMaxOpidByPrefix(@Param("prefix") String prefix);

    @Modifying
    @Query("update OpConsultation c set c.dataSource = 'ACTUAL' where c.dataSource is null")
    int backfillMissingDataSource();

    @Query(value = "select c from OpConsultation c join fetch c.patient where c.registrationType is null or c.dataSource is null")
    List<OpConsultation> findMissingMetadata(Pageable pageable);

    @Query("select c from OpConsultation c join fetch c.patient where c.registrationType is null or c.dataSource is null")
    List<OpConsultation> findMissingMetadata();

    @Query("select c from OpConsultation c join fetch c.patient p where c.dataSource = :dataSource order by c.createdAt desc, c.id desc")
    List<OpConsultation> findByDataSourceWithPatient(@Param("dataSource") String dataSource);

    @Query("""
        select c from OpConsultation c
        join fetch c.patient p
        where c.registrationDate = :regDate
          and (:doctor is null or trim(:doctor) = '' or lower(c.doctor) like lower(concat('%', :doctor, '%')))
          and (:specialization is null or trim(:specialization) = '' or lower(c.specialization) = lower(:specialization))
        order by c.createdAt desc, c.id desc
        """)
    List<OpConsultation> findByRegistrationDateWithPatient(
        @Param("regDate") LocalDate regDate,
        @Param("doctor") String doctor,
        @Param("specialization") String specialization
    );

    @Query("""
        select c.specialization, coalesce(c.dataSource, 'ACTUAL'), coalesce(c.registrationType, 'NEW'), count(c)
        from OpConsultation c
        where c.registrationDate = :date
        group by c.specialization, coalesce(c.dataSource, 'ACTUAL'), coalesce(c.registrationType, 'NEW')
        """)
    List<Object[]> countGroupedBySpecializationAndSource(@Param("date") LocalDate date);

    @Query("""
        select c from OpConsultation c
        join fetch c.patient p
        where :q = ''
           or lower(c.opid) like lower(concat('%', :q, '%'))
           or lower(p.pmrn) like lower(concat('%', :q, '%'))
           or lower(p.firstName) like lower(concat('%', :q, '%'))
           or lower(p.lastName) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or p.mobileNumber like concat('%', :q, '%')
        order by c.createdAt desc, c.id desc
        """)
    List<OpConsultation> searchForIpLookup(@Param("q") String query);

    @Query("""
        select c from OpConsultation c
        join fetch c.patient p
        where :q = ''
           or lower(c.opid) like lower(concat('%', :q, '%'))
           or lower(p.pmrn) like lower(concat('%', :q, '%'))
           or lower(p.firstName) like lower(concat('%', :q, '%'))
           or lower(p.lastName) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or p.mobileNumber like concat('%', :q, '%')
        order by c.createdAt desc, c.id desc
        """)
    List<OpConsultation> searchForIpLookup(@Param("q") String query, Pageable pageable);

    @Query("""
        select c from OpConsultation c
        join fetch c.patient p
        left join fetch p.addressRecord addr
        where (:registrationType is null or c.registrationType = :registrationType)
          and (:dataSource is null or c.dataSource = :dataSource)
          and (:fromDate is null or c.registrationDate >= :fromDate)
          and (:toDate is null or c.registrationDate <= :toDate)
          and (:specialization is null or lower(c.specialization) = lower(:specialization))
          and (:doctor is null or lower(c.doctor) = lower(:doctor))
          and (:patientType is null or lower(c.patientType) = lower(:patientType))
          and (:unitName is null or lower(c.unitName) = lower(:unitName))
          and (:feeType is null or lower(coalesce(c.feeType, '')) = lower(:feeType))
          and (:caseType is null or lower(coalesce(c.caseType, '')) = lower(:caseType))
          and (
              :address is null
              or lower(coalesce(p.address, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(p.area, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(p.city, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(p.state, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(p.country, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.addressLine, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.locality, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.village, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.mandal, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.district, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.state, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.country, '')) like lower(concat('%', :address, '%'))
              or lower(coalesce(addr.pin, '')) like lower(concat('%', :address, '%'))
          )
        order by c.createdAt desc, c.id desc
        """)
    List<OpConsultation> findForReport(
        @Param("registrationType") String registrationType,
        @Param("dataSource") String dataSource,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("specialization") String specialization,
        @Param("doctor") String doctor,
        @Param("patientType") String patientType,
        @Param("unitName") String unitName,
        @Param("feeType") String feeType,
        @Param("caseType") String caseType,
        @Param("address") String address
    );

    @Query("""
        select new com.hospital.management.dto.OpDashboardRow(
            c.id,
            p.id,
            c.opid,
            p.opid,
            coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end),
            coalesce(c.dataSource, coalesce(p.dataSource, 'ACTUAL')),
            c.registrationDate,
            p.gender,
            p.age,
            p.ageUnit,
            p.abhaId,
            p.aadharNumber,
            p.mlc,
            c.patientType,
            c.specialization,
            c.doctor,
            c.unitName,
            c.feeType,
            c.consultationFee,
            c.charity,
            c.netAmount,
            c.caseType,
            c.createdBy,
            addr.district,
            p.city,
            addr.mandal,
            addr.village
        )
        from OpConsultation c
        join c.patient p
        left join p.addressRecord addr
        where (:registrationType is null or coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = :registrationType)
          and (:dataSource is null or coalesce(c.dataSource, coalesce(p.dataSource, 'ACTUAL')) = :dataSource)
          and (:fromDate is null or c.registrationDate >= :fromDate)
          and (:toDate is null or c.registrationDate <= :toDate)
          and (:specialization is null or lower(c.specialization) = lower(:specialization))
          and (:doctor is null or lower(c.doctor) = lower(:doctor))
          and (:patientType is null or lower(c.patientType) = lower(:patientType))
          and (:unitName is null or lower(c.unitName) = lower(:unitName))
          and (:feeType is null or lower(coalesce(c.feeType, '')) = lower(:feeType))
          and (:caseType is null or lower(coalesce(c.caseType, '')) = lower(:caseType))
        order by c.registrationDate desc, c.id desc
        """)
    List<OpDashboardRow> findForDashboard(
        @Param("registrationType") String registrationType,
        @Param("dataSource") String dataSource,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("specialization") String specialization,
        @Param("doctor") String doctor,
        @Param("patientType") String patientType,
        @Param("unitName") String unitName,
        @Param("feeType") String feeType,
        @Param("caseType") String caseType
    );
}
