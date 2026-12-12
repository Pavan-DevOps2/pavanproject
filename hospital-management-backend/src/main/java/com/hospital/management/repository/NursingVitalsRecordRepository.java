package com.hospital.management.repository;

import com.hospital.management.entity.NursingVitalsRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NursingVitalsRecordRepository extends JpaRepository<NursingVitalsRecord, Long> {
    List<NursingVitalsRecord> findByIpidInOrderByRecordedAtDescIdDesc(Collection<String> ipids);
    @Query("""
        select v from NursingVitalsRecord v
        join fetch v.ipAdmission a
        join fetch a.patient pt
        where (:ipid is null or trim(:ipid) = '' or upper(v.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
          and (:alertFlag is null or upper(:alertFlag) = 'ALL' or upper(v.alertFlag) = upper(:alertFlag))
        order by v.recordedAt desc, v.id desc
        """)
    List<NursingVitalsRecord> search(
        @Param("ipid") String ipid,
        @Param("wardName") String wardName,
        @Param("alertFlag") String alertFlag
    );

    List<NursingVitalsRecord> findTop5ByIpidOrderByRecordedAtDescIdDesc(String ipid);
}
