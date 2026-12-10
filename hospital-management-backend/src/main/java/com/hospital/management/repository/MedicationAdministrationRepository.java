package com.hospital.management.repository;

import com.hospital.management.entity.MedicationAdministration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MedicationAdministrationRepository extends JpaRepository<MedicationAdministration, Long> {
    Optional<MedicationAdministration> findByMedicationOrderIdAndScheduledDateAndScheduledTimeLabel(
        Long medicationOrderId, LocalDate scheduledDate, String scheduledTimeLabel
    );

    @Query("""
        select l from MedicationAdministration l
        join fetch l.medicationOrder mo
        join fetch l.ipAdmission a
        join fetch a.patient pt
        where upper(l.ipid) = upper(:ipid)
        order by l.scheduledDate asc, l.scheduledTimeLabel asc, l.id asc
        """)
    List<MedicationAdministration> findByIpidOrdered(@Param("ipid") String ipid);

    @Query("""
        select l from MedicationAdministration l
        join fetch l.medicationOrder mo
        join fetch l.ipAdmission a
        join fetch a.patient pt
        where l.scheduledDate = :scheduledDate
          and (:ipid is null or trim(:ipid) = '' or upper(l.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
        order by l.scheduledTimeLabel asc, a.bedNumber asc, l.id asc
        """)
    List<MedicationAdministration> findScheduleForDate(
        @Param("scheduledDate") LocalDate scheduledDate,
        @Param("ipid") String ipid,
        @Param("wardName") String wardName
    );
}
