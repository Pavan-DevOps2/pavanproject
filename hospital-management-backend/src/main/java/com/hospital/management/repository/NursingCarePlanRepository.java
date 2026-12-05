package com.hospital.management.repository;

import com.hospital.management.entity.NursingCarePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NursingCarePlanRepository extends JpaRepository<NursingCarePlan, Long> {
    @Query("select max(p.planCode) from NursingCarePlan p where p.planCode like concat(:prefix, '%')")
    Optional<String> findMaxPlanCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByPlanCode(String planCode);

    @Query("""
        select p from NursingCarePlan p
        join fetch p.ipAdmission a
        join fetch a.patient pt
        where (:ipid is null or trim(:ipid) = '' or upper(p.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(p.status) = upper(:status))
        order by p.id desc
        """)
    List<NursingCarePlan> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );
}
