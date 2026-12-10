package com.hospital.management.repository;

import com.hospital.management.entity.BbCrossmatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbCrossmatchRepository extends JpaRepository<BbCrossmatch, Long> {
    @Query("select max(x.crossmatchCode) from BbCrossmatch x where x.crossmatchCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByCrossmatchCode(String crossmatchCode);

    @Query("""
        select x from BbCrossmatch x
        join fetch x.bloodRequest r
        join fetch x.componentUnit u
        where upper(r.ipid) = upper(:ipid)
        order by x.resultDateTime asc, x.id asc
        """)
    List<BbCrossmatch> findByIpidOrderByIdAsc(@Param("ipid") String ipid);

    @Query("""
        select x from BbCrossmatch x
        join fetch x.bloodRequest r
        join fetch x.componentUnit u
        where x.id = :id
        """)
    Optional<BbCrossmatch> findDetailedById(@Param("id") Long id);

    @Query("""
        select x from BbCrossmatch x
        join fetch x.bloodRequest r
        join fetch x.componentUnit u
        where (:requestId is null or r.id = :requestId)
          and (:status is null or upper(:status) = 'ALL' or upper(x.status) = upper(:status))
        order by x.id desc
        """)
    List<BbCrossmatch> search(
        @Param("requestId") Long requestId,
        @Param("status") String status
    );
}
