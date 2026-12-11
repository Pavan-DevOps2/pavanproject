package com.hospital.management.repository;

import com.hospital.management.entity.MrdFileDeficiency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MrdFileDeficiencyRepository extends JpaRepository<MrdFileDeficiency, Long> {
    List<MrdFileDeficiency> findByMrdFileIdOrderByStatusAscIdDesc(Long mrdFileId);
    long countByMrdFileIdAndStatus(Long mrdFileId, String status);

    @Query("""
        select d from MrdFileDeficiency d
        join fetch d.mrdFile f
        where (:status is null or :status = '' or upper(d.status) = upper(:status))
        order by d.createdAt desc, d.id desc
        """)
    List<MrdFileDeficiency> findAllWithFile(@Param("status") String status);
}
