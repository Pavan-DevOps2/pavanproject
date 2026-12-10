package com.hospital.management.repository;

import com.hospital.management.entity.NursingLineTracker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NursingLineTrackerRepository extends JpaRepository<NursingLineTracker, Long> {
    @Query("""
        select l from NursingLineTracker l
        join fetch l.ipAdmission a
        join fetch a.patient p
        where (:ipid is null or trim(:ipid) = '' or upper(l.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:status is null or upper(:status) = 'ALL' or upper(l.status) = upper(:status))
        order by l.insertedAt desc, l.id desc
        """)
    List<NursingLineTracker> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("status") String status
    );
}
