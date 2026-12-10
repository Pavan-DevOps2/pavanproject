package com.hospital.management.repository;

import com.hospital.management.entity.IpDietMealLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IpDietMealLogRepository extends JpaRepository<IpDietMealLog, Long> {
    Optional<IpDietMealLog> findByDietOrderIdAndMealDateAndMealSlotIgnoreCase(
        Long dietOrderId, LocalDate mealDate, String mealSlot
    );

    @Query("""
        select m from IpDietMealLog m
        join fetch m.dietOrder d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where m.mealDate = :mealDate
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
        order by a.wardName asc, a.bedNumber asc, m.mealSlot asc
        """)
    List<IpDietMealLog> findByMealDateAndWard(
        @Param("mealDate") LocalDate mealDate,
        @Param("wardName") String wardName
    );

    @Query("""
        select m from IpDietMealLog m
        join fetch m.dietOrder d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where upper(m.ipid) = upper(:ipid)
          and m.mealDate = :mealDate
        order by m.mealSlot asc, m.id asc
        """)
    List<IpDietMealLog> findByIpidAndMealDate(
        @Param("ipid") String ipid,
        @Param("mealDate") LocalDate mealDate
    );
}
