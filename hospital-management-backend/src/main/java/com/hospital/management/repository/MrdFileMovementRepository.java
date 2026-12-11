package com.hospital.management.repository;

import com.hospital.management.entity.MrdFileMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MrdFileMovementRepository extends JpaRepository<MrdFileMovement, Long> {
    List<MrdFileMovement> findByMrdFileIdOrderByIssuedAtDescIdDesc(Long mrdFileId);
    Optional<MrdFileMovement> findFirstByMrdFileIdAndStatusOrderByIssuedAtDesc(Long mrdFileId, String status);

    @Query("""
        select m from MrdFileMovement m
        join fetch m.mrdFile f
        where (:status is null or :status = '' or upper(m.status) = upper(:status))
        order by m.issuedAt desc, m.id desc
        """)
    List<MrdFileMovement> findAllWithFile(@Param("status") String status);
}
