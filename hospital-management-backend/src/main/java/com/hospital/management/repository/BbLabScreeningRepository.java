package com.hospital.management.repository;

import com.hospital.management.entity.BbLabScreening;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbLabScreeningRepository extends JpaRepository<BbLabScreening, Long> {
    @Query("select s from BbLabScreening s join fetch s.collection c join fetch c.donor where c.id = :collectionId")
    Optional<BbLabScreening> findByCollectionId(@Param("collectionId") Long collectionId);

    @Query("""
        select s from BbLabScreening s
        join fetch s.collection c
        join fetch c.donor d
        where (:status is null or upper(:status) = 'ALL' or upper(s.finalStatus) = upper(:status))
        order by s.id desc
        """)
    List<BbLabScreening> search(@Param("status") String status);
}
