package com.hospital.management.repository;

import com.hospital.management.entity.NursingShiftHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NursingShiftHandoverRepository extends JpaRepository<NursingShiftHandover, Long> {
    @Query("select max(h.handoverCode) from NursingShiftHandover h where h.handoverCode like concat(:prefix, '%')")
    Optional<String> findMaxHandoverCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByHandoverCode(String handoverCode);

    Optional<NursingShiftHandover> findByShiftDateAndShiftTypeIgnoreCaseAndWardNameIgnoreCase(
        LocalDate shiftDate, String shiftType, String wardName
    );

    @Query("""
        select distinct h from NursingShiftHandover h
        left join fetch h.items i
        where (:wardName is null or trim(:wardName) = '' or upper(h.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(h.status) = upper(:status))
        order by h.shiftDate desc, h.id desc
        """)
    List<NursingShiftHandover> search(
        @Param("wardName") String wardName,
        @Param("status") String status
    );

    @Query("select distinct h from NursingShiftHandover h left join fetch h.items i where h.id = :id")
    Optional<NursingShiftHandover> findDetailedById(@Param("id") Long id);
}
