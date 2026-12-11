package com.hospital.management.repository;

import com.hospital.management.entity.MrdEncounterDiagnosis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface MrdEncounterDiagnosisRepository extends JpaRepository<MrdEncounterDiagnosis, Long> {
    List<MrdEncounterDiagnosis> findByMrdFileIdOrderByDiagnosisTypeAscIdAsc(Long mrdFileId);
    long countByMrdFileId(Long mrdFileId);

    @Query("""
        select d.icdCode, d.icdTitle, count(d.id)
        from MrdEncounterDiagnosis d
        join d.mrdFile f
        where (:patientSource = 'ALL' or coalesce(f.dataSource, 'ACTUAL') = :patientSource)
          and (:fromDt is null or d.createdAt >= :fromDt)
          and (:toDt is null or d.createdAt <= :toDt)
        group by d.icdCode, d.icdTitle
        order by count(d.id) desc
        """)
    List<Object[]> countTopDiagnoses(
        @Param("fromDt") LocalDateTime fromDt,
        @Param("toDt") LocalDateTime toDt,
        @Param("patientSource") String patientSource
    );
}
