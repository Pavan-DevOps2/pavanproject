package com.hospital.management.repository;

import com.hospital.management.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    long countByRegistrationDate(LocalDate registrationDate);

    boolean existsByPmrn(String pmrn);

    Optional<Patient> findByPmrn(String pmrn);

    boolean existsByOpid(String opid);

    List<Patient> findAllByOrderByCreatedAtDescIdDesc();

    Page<Patient> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    @Modifying
    @Query("update Patient p set p.dataSource = 'ACTUAL' where p.dataSource is null")
    int backfillMissingDataSource();

    @Query("""
        select p from Patient p
        where p.addressRecord is null
           or (p.opid is not null and not exists (select 1 from OpConsultation c where c.opid = p.opid))
        order by p.id asc
        """)
    List<Patient> findPatientsNeedingBackfill(Pageable pageable);

    List<Patient> findByDataSource(String dataSource);

    List<Patient> findByDataSourceOrderByCreatedAtDescIdDesc(String dataSource, Pageable pageable);

    @Query("select p from Patient p order by p.createdAt desc, p.id desc")
    List<Patient> findRecentForBulk(Pageable pageable);

    long countByDataSourceAndRegistrationDate(String dataSource, LocalDate registrationDate);

    List<Patient> findByDataSourceIsNull();

    @Query("select max(p.pmrn) from Patient p where p.pmrn like concat(:prefix, '%')")
    Optional<String> findMaxPmrnByPrefix(@Param("prefix") String prefix);

    @Query("select max(p.opid) from Patient p where p.opid like concat(:prefix, '%')")
    Optional<String> findMaxOpidByPrefix(@Param("prefix") String prefix);

    @Query("""
        select distinct p from Patient p
        left join p.consultations c
        where :q = ''
           or lower(p.pmrn) like lower(concat('%', :q, '%'))
           or lower(p.opid) like lower(concat('%', :q, '%'))
           or lower(c.opid) like lower(concat('%', :q, '%'))
           or lower(p.firstName) like lower(concat('%', :q, '%'))
           or lower(coalesce(p.middleName, '')) like lower(concat('%', :q, '%'))
           or lower(p.lastName) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or lower(concat(coalesce(p.title, ''), ' ', p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', coalesce(p.middleName, ''), ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or p.mobileNumber like concat('%', :q, '%')
        order by p.createdAt desc, p.id desc
        """)
    List<Patient> search(@Param("q") String query);

    @Query("""
        select distinct p from Patient p
        left join p.consultations c
        where :q = ''
           or lower(p.pmrn) like lower(concat('%', :q, '%'))
           or lower(p.opid) like lower(concat('%', :q, '%'))
           or lower(c.opid) like lower(concat('%', :q, '%'))
           or lower(p.firstName) like lower(concat('%', :q, '%'))
           or lower(coalesce(p.middleName, '')) like lower(concat('%', :q, '%'))
           or lower(p.lastName) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or lower(concat(coalesce(p.title, ''), ' ', p.firstName, ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or lower(concat(p.firstName, ' ', coalesce(p.middleName, ''), ' ', p.lastName)) like lower(concat('%', :q, '%'))
           or p.mobileNumber like concat('%', :q, '%')
        order by p.createdAt desc, p.id desc
        """)
    List<Patient> search(@Param("q") String query, Pageable pageable);
}
