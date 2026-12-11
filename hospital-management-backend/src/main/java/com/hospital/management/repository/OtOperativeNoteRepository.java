package com.hospital.management.repository;

import com.hospital.management.entity.OtOperativeNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OtOperativeNoteRepository extends JpaRepository<OtOperativeNote, Long> {
    Optional<OtOperativeNote> findBySurgeryCaseId(Long surgeryCaseId);
    List<OtOperativeNote> findBySurgeryCaseIdIn(List<Long> caseIds);

    @Query("""
        select n from OtOperativeNote n
        join fetch n.surgeryCase c
        where c.ipid = :ipid
        order by c.scheduledStart desc, n.id desc
        """)
    List<OtOperativeNote> findByIpid(@Param("ipid") String ipid);
}
