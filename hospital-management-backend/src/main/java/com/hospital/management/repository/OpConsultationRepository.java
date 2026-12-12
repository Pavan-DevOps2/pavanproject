package com.hospital.management.repository;

import com.hospital.management.dto.OpClinicalDtos;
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

    @Query("select c from OpConsultation c join fetch c.patient p left join fetch p.addressRecord where upper(c.opid) = upper(:opid)")
    Optional<OpConsultation> findByOpidWithPatient(@Param("opid") String opid);

    long countByPatientId(Long patientId);

    List<OpConsultation> findByPatientIdOrderByCreatedAtDescIdDesc(Long patientId);

    List<OpConsultation> findByPatientIdInOrderByCreatedAtDescIdDesc(Collection<Long> patientIds);

    @Query("select c.patient.id from OpConsultation c where c.opid like concat(:prefix, '%') order by c.id desc")
    List<Long> findPatientIdsByOpidPrefix(@Param("prefix") String prefix, Pageable pageable);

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
        select new com.hospital.management.dto.OpClinicalDtos$OpQueueItemResponse(
            c.id,
            c.opid,
            p.id,
            p.pmrn,
            trim(concat(coalesce(p.firstName, ''), ' ', coalesce(p.lastName, ''))),
            p.age,
            p.ageUnit,
            p.gender,
            p.mobileNumber,
            c.doctor,
            c.specialization,
            c.unitName,
            c.registrationDate,
            c.createdAt,
            coalesce(oc.consultationStatus, 'WAITING'),
            oc.provisionalDiagnosis,
            case when oc.admissionAdvised = true then true else false end,
            oc.admissionAdviceNotes
        )
        from OpConsultation c
        join c.patient p
        left join OpClinicalConsultation oc on oc.opConsultation = c
        where c.registrationDate = :regDate
          and (:doctor is null or trim(:doctor) = '' or lower(c.doctor) like lower(concat('%', :doctor, '%')))
          and (:specialization is null or trim(:specialization) = '' or lower(c.specialization) = lower(:specialization))
          and (:status is null or trim(:status) = '' or upper(:status) = 'ALL' or upper(coalesce(oc.consultationStatus, 'WAITING')) = upper(:status))
        order by c.createdAt desc, c.id desc
        """)
    List<OpClinicalDtos.OpQueueItemResponse> findDoctorOpQueueRows(
        @Param("regDate") LocalDate regDate,
        @Param("doctor") String doctor,
        @Param("specialization") String specialization,
        @Param("status") String status
    );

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
        where c.opid like concat(:q, '%')
           or p.pmrn like concat(:q, '%')
           or p.mobileNumber like concat(:q, '%')
           or lower(p.firstName) like lower(concat(:q, '%'))
           or lower(p.lastName) like lower(concat(:q, '%'))
        order by c.createdAt desc, c.id desc
        """)
    List<OpConsultation> searchForIpLookupFastPrefix(@Param("q") String query, Pageable pageable);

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
    List<OpConsultation> findForReportPage(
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
        @Param("address") String address,
        Pageable pageable
    );

    @Query("""
        select
            count(c.id),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.dataSource, 'ACTUAL') = 'ACTUAL' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.dataSource, 'ACTUAL') = 'SYSTEM' then 1 else 0 end), 0),
            count(distinct p.id)
        from OpConsultation c
        join c.patient p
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
        """)
    List<Object[]> summarizeReportTotals(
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

    @Query("""
        select
            case :groupBy
                when 'doctor' then coalesce(nullif(trim(c.doctor), ''), 'Unspecified')
                when 'patientType' then coalesce(nullif(trim(c.patientType), ''), 'Unspecified')
                when 'unitName' then coalesce(nullif(trim(c.unitName), ''), 'Unspecified')
                when 'feeType' then coalesce(nullif(trim(c.feeType), ''), 'Unspecified')
                when 'caseType' then coalesce(nullif(trim(c.caseType), ''), 'Unspecified')
                else coalesce(nullif(trim(c.specialization), ''), 'Unspecified')
            end,
            count(c.id),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, 'NEW') = 'OLD' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            count(distinct p.id)
        from OpConsultation c
        join c.patient p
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
        group by
            case :groupBy
                when 'doctor' then coalesce(nullif(trim(c.doctor), ''), 'Unspecified')
                when 'patientType' then coalesce(nullif(trim(c.patientType), ''), 'Unspecified')
                when 'unitName' then coalesce(nullif(trim(c.unitName), ''), 'Unspecified')
                when 'feeType' then coalesce(nullif(trim(c.feeType), ''), 'Unspecified')
                when 'caseType' then coalesce(nullif(trim(c.caseType), ''), 'Unspecified')
                else coalesce(nullif(trim(c.specialization), ''), 'Unspecified')
            end
        """)
    List<Object[]> groupReportSummary(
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
        @Param("groupBy") String groupBy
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

    @Query("""
        select
            count(c.id),
            count(distinct p.id),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.dataSource, coalesce(p.dataSource, 'ACTUAL')) = 'SYSTEM' then 1 else 0 end), 0),
            coalesce(sum(coalesce(c.consultationFee, 0)), 0),
            coalesce(sum(coalesce(c.charity, 0)), 0),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end) else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end) else 0 end), 0),
            coalesce(sum(case when coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end) > 0 and upper(trim(coalesce(c.feeType, ''))) <> 'FREE' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.charity, 0) > 0 then 1 else 0 end), 0),
            coalesce(sum(case when p.age is not null and ((upper(coalesce(p.ageUnit, 'Y')) = 'Y' and p.age < 18) or (upper(coalesce(p.ageUnit, 'Y')) = 'M' and p.age < 216) or (upper(coalesce(p.ageUnit, 'Y')) = 'D' and p.age < 6570)) then 1 else 0 end), 0),
            coalesce(sum(case when p.age is not null and ((upper(coalesce(p.ageUnit, 'Y')) = 'Y' and p.age >= 18 and p.age < 60) or (upper(coalesce(p.ageUnit, 'Y')) = 'M' and p.age >= 216 and p.age < 720) or (upper(coalesce(p.ageUnit, 'Y')) = 'D' and p.age >= 6570 and p.age < 21900)) then 1 else 0 end), 0),
            coalesce(sum(case when p.age is not null and ((upper(coalesce(p.ageUnit, 'Y')) = 'Y' and p.age >= 60) or (upper(coalesce(p.ageUnit, 'Y')) = 'M' and p.age >= 720) or (upper(coalesce(p.ageUnit, 'Y')) = 'D' and p.age >= 21900)) then 1 else 0 end), 0),
            coalesce(sum(case when p.mlc = true then 1 else 0 end), 0),
            coalesce(sum(case when p.abhaId is not null and trim(p.abhaId) <> '' then 1 else 0 end), 0),
            coalesce(sum(case when p.aadharNumber is not null and trim(p.aadharNumber) <> '' then 1 else 0 end), 0)
        from OpConsultation c
        join c.patient p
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
        """)
    List<Object[]> summarizeDashboardMetrics(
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

    @Query("""
        select
            coalesce(nullif(trim(c.feeType), ''), 'Unspecified'),
            count(c.id),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            coalesce(sum(coalesce(c.consultationFee, 0)), 0),
            coalesce(sum(coalesce(c.charity, 0)), 0),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0)
        from OpConsultation c
        join c.patient p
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
        group by coalesce(nullif(trim(c.feeType), ''), 'Unspecified')
        """)
    List<Object[]> groupDashboardFeeType(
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

    @Query("""
        select
            case :groupField
                when 'patientType' then coalesce(nullif(trim(c.patientType), ''), 'Unspecified')
                when 'caseType' then coalesce(nullif(trim(c.caseType), ''), 'Unspecified')
                else coalesce(nullif(trim(c.specialization), ''), 'Unspecified')
            end,
            count(c.id),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('MALE', 'M') then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' and upper(trim(coalesce(p.gender, ''))) in ('FEMALE', 'F') then 1 else 0 end), 0),
            count(distinct p.id),
            coalesce(sum(coalesce(c.consultationFee, 0)), 0),
            coalesce(sum(coalesce(c.charity, 0)), 0),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0)
        from OpConsultation c
        join c.patient p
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
        group by
            case :groupField
                when 'patientType' then coalesce(nullif(trim(c.patientType), ''), 'Unspecified')
                when 'caseType' then coalesce(nullif(trim(c.caseType), ''), 'Unspecified')
                else coalesce(nullif(trim(c.specialization), ''), 'Unspecified')
            end
        """)
    List<Object[]> groupDashboardByField(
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
        @Param("groupField") String groupField
    );

    @Query("""
        select
            coalesce(nullif(trim(c.doctor), ''), 'Unspecified'),
            coalesce(nullif(trim(c.specialization), ''), 'Unspecified'),
            coalesce(nullif(trim(c.unitName), ''), 'Unspecified'),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            count(c.id),
            coalesce(sum(coalesce(c.consultationFee, 0)), 0),
            coalesce(sum(coalesce(c.charity, 0)), 0),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0)
        from OpConsultation c
        join c.patient p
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
        group by
            coalesce(nullif(trim(c.doctor), ''), 'Unspecified'),
            coalesce(nullif(trim(c.specialization), ''), 'Unspecified'),
            coalesce(nullif(trim(c.unitName), ''), 'Unspecified')
        """)
    List<Object[]> groupDashboardDoctorUnit(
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

    @Query("""
        select
            coalesce(nullif(trim(c.createdBy), ''), 'SYSTEM'),
            count(c.id),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            coalesce(sum(coalesce(c.consultationFee, 0)), 0),
            coalesce(sum(coalesce(c.charity, 0)), 0),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0),
            coalesce(sum(case when upper(trim(coalesce(c.feeType, ''))) = 'CASH' then coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end) else 0 end), 0),
            coalesce(sum(case when upper(trim(coalesce(c.feeType, ''))) <> 'CASH' then coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end) else 0 end), 0)
        from OpConsultation c
        join c.patient p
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
        group by coalesce(nullif(trim(c.createdBy), ''), 'SYSTEM')
        """)
    List<Object[]> groupDashboardCounter(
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

    @Query("""
        select
            c.registrationDate,
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = 'NEW' then 1 else 0 end), 0),
            coalesce(sum(case when coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) <> 'NEW' then 1 else 0 end), 0),
            count(c.id),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0)
        from OpConsultation c
        join c.patient p
        where c.registrationDate is not null
          and (:registrationType is null or coalesce(c.registrationType, case when c.opid = p.opid then 'NEW' else 'OLD' end) = :registrationType)
          and (:dataSource is null or coalesce(c.dataSource, coalesce(p.dataSource, 'ACTUAL')) = :dataSource)
          and (:fromDate is null or c.registrationDate >= :fromDate)
          and (:toDate is null or c.registrationDate <= :toDate)
          and (:specialization is null or lower(c.specialization) = lower(:specialization))
          and (:doctor is null or lower(c.doctor) = lower(:doctor))
          and (:patientType is null or lower(c.patientType) = lower(:patientType))
          and (:unitName is null or lower(c.unitName) = lower(:unitName))
          and (:feeType is null or lower(coalesce(c.feeType, '')) = lower(:feeType))
          and (:caseType is null or lower(coalesce(c.caseType, '')) = lower(:caseType))
        group by c.registrationDate
        order by c.registrationDate asc
        """)
    List<Object[]> groupDashboardDailyTrend(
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

    @Query("""
        select
            coalesce(nullif(trim(addr.district), ''), coalesce(nullif(trim(p.city), ''), 'Unspecified')),
            coalesce(nullif(trim(addr.mandal), ''), '—'),
            coalesce(nullif(trim(addr.village), ''), '—'),
            count(c.id),
            count(distinct p.id),
            coalesce(sum(coalesce(c.netAmount, case when (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) > 0 then (coalesce(c.consultationFee, 0) - coalesce(c.charity, 0)) else 0 end)), 0)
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
        group by
            coalesce(nullif(trim(addr.district), ''), coalesce(nullif(trim(p.city), ''), 'Unspecified')),
            coalesce(nullif(trim(addr.mandal), ''), '—'),
            coalesce(nullif(trim(addr.village), ''), '—')
        order by count(c.id) desc
        """)
    List<Object[]> groupDashboardGeography(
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
        Pageable pageable
    );
}
