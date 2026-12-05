package com.hospital.management.repository;

import com.hospital.management.entity.NursingCareTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NursingCareTaskRepository extends JpaRepository<NursingCareTask, Long> {
    @Query("""
        select t from NursingCareTask t
        join fetch t.ipAdmission a
        join fetch a.patient pt
        left join fetch t.carePlan cp
        where (:ipid is null or trim(:ipid) = '' or upper(t.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(t.status) = upper(:status))
        order by t.dueAt asc, t.id desc
        """)
    List<NursingCareTask> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );

    List<NursingCareTask> findByIpAdmissionIdAndStatusIn(Long admissionId, List<String> statuses);
}
