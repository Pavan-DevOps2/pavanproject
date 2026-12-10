package com.hospital.management.repository;

import com.hospital.management.entity.NursingProgressNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NursingProgressNoteRepository extends JpaRepository<NursingProgressNote, Long> {
    @Query("""
        select n from NursingProgressNote n
        join fetch n.ipAdmission a
        join fetch a.patient p
        where (:ipid is null or trim(:ipid) = '' or upper(n.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
        order by n.recordedAt desc, n.id desc
        """)
    List<NursingProgressNote> search(@Param("ipid") String ipid, @Param("wardName") String wardName);
}
