package com.hospital.management.repository;

import com.hospital.management.entity.MrdFileRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MrdFileRecordRepository extends JpaRepository<MrdFileRecord, Long> {
    Optional<MrdFileRecord> findByMrdFileNumberIgnoreCase(String mrdFileNumber);
    Optional<MrdFileRecord> findByIpAdmissionId(Long ipAdmissionId);
    Optional<MrdFileRecord> findByOpConsultationId(Long opConsultationId);
    boolean existsByIpAdmissionId(Long ipAdmissionId);
    boolean existsByOpConsultationId(Long opConsultationId);
    long countByRackLocationId(Long rackLocationId);

    @Query("select f from MrdFileRecord f left join fetch f.rackLocation left join fetch f.patient left join fetch f.ipAdmission where f.id = :id")
    Optional<MrdFileRecord> findByIdWithDetails(@Param("id") Long id);

    @Query(
        value = """
            select f from MrdFileRecord f
            left join fetch f.rackLocation r
            where (:status is null or :status = '' or upper(f.status) = upper(:status))
              and (:encounterType is null or :encounterType = '' or upper(f.encounterType) = upper(:encounterType))
              and (:movementStatus is null or :movementStatus = '' or upper(f.currentMovementStatus) = upper(:movementStatus))
              and (:mlcOnly = false or f.mlcFlag = true)
              and (:patientSource = 'ALL' or coalesce(f.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(f.mrdFileNumber) like lower(concat('%', :q, '%'))
                   or lower(f.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(f.patientName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.doctorName, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.department, '')) like lower(concat('%', :q, '%')))
            order by f.updatedAt desc, f.id desc
            """,
        countQuery = """
            select count(f.id) from MrdFileRecord f
            where (:status is null or :status = '' or upper(f.status) = upper(:status))
              and (:encounterType is null or :encounterType = '' or upper(f.encounterType) = upper(:encounterType))
              and (:movementStatus is null or :movementStatus = '' or upper(f.currentMovementStatus) = upper(:movementStatus))
              and (:mlcOnly = false or f.mlcFlag = true)
              and (:patientSource = 'ALL' or coalesce(f.dataSource, 'ACTUAL') = :patientSource)
              and (:q = '' or lower(f.mrdFileNumber) like lower(concat('%', :q, '%'))
                   or lower(f.pmrn) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.ipid, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.opid, '')) like lower(concat('%', :q, '%'))
                   or lower(f.patientName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.doctorName, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(f.department, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<MrdFileRecord> search(
        @Param("q") String q,
        @Param("status") String status,
        @Param("encounterType") String encounterType,
        @Param("movementStatus") String movementStatus,
        @Param("mlcOnly") boolean mlcOnly,
        @Param("patientSource") String patientSource,
        Pageable pageable
    );

    @Query("select f from MrdFileRecord f where :patientSource = 'ALL' or coalesce(f.dataSource, 'ACTUAL') = :patientSource")
    List<MrdFileRecord> findAllBySource(@Param("patientSource") String patientSource);
}
