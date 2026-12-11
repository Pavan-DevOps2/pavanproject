package com.hospital.management.repository;

import com.hospital.management.entity.MrdRackLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MrdRackLocationRepository extends JpaRepository<MrdRackLocation, Long> {
    Optional<MrdRackLocation> findByRackCodeIgnoreCase(String rackCode);
    boolean existsByRackCodeIgnoreCase(String rackCode);

    @Query("""
        select r from MrdRackLocation r
        where (:activeOnly = false or r.active = true)
          and (:q = '' or lower(r.rackCode) like lower(concat('%', :q, '%'))
               or lower(r.roomName) like lower(concat('%', :q, '%'))
               or lower(r.rackLabel) like lower(concat('%', :q, '%')))
        order by r.roomName asc, r.rackCode asc
        """)
    List<MrdRackLocation> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
