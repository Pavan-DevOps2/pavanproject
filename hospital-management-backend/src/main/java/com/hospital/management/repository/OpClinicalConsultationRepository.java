package com.hospital.management.repository;

import com.hospital.management.entity.OpClinicalConsultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OpClinicalConsultationRepository extends JpaRepository<OpClinicalConsultation, Long> {
    @Query("""
        select oc from OpClinicalConsultation oc
        left join fetch oc.prescriptions
        join fetch oc.opConsultation c
        join fetch c.patient p
        where upper(oc.opid) = upper(:opid)
        """)
    Optional<OpClinicalConsultation> findDetailedByOpid(@Param("opid") String opid);

    @Query("""
        select distinct oc from OpClinicalConsultation oc
        left join fetch oc.prescriptions
        join fetch oc.opConsultation c
        join fetch c.patient p
        where (:opid is not null and trim(:opid) <> '' and upper(oc.opid) = upper(:opid))
           or (:pmrn is not null and trim(:pmrn) <> '' and upper(p.pmrn) = upper(:pmrn))
           or (:patientId is not null and p.id = :patientId)
        order by oc.updatedAt desc, oc.id desc
        """)
    List<OpClinicalConsultation> findWithPrescriptionsByPatientOrOpid(
        @Param("opid") String opid,
        @Param("pmrn") String pmrn,
        @Param("patientId") Long patientId
    );

    @Query("""
        select oc from OpClinicalConsultation oc
        where upper(oc.opid) in :opids
        """)
    List<OpClinicalConsultation> findByOpidIn(@Param("opids") Collection<String> opids);

    @Query("""
        select oc from OpClinicalConsultation oc
        join fetch oc.opConsultation c
        join fetch c.patient p
        where oc.admissionAdvised = true
        order by oc.updatedAt desc, oc.id desc
        """)
    List<OpClinicalConsultation> findAdmissionAdvised();
}
