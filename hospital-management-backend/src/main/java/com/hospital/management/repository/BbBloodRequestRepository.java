package com.hospital.management.repository;

import com.hospital.management.entity.BbBloodRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbBloodRequestRepository extends JpaRepository<BbBloodRequest, Long> {
    @Query("select max(r.requestCode) from BbBloodRequest r where r.requestCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByRequestCode(String requestCode);

    @Query("""
        select r from BbBloodRequest r
        left join fetch r.patient p
        left join fetch r.ipAdmission a
        where upper(r.ipid) = upper(:ipid)
        order by r.requestDateTime asc, r.id asc
        """)
    List<BbBloodRequest> findByIpidOrderByRequestDateTimeAsc(@Param("ipid") String ipid);

    @Query("""
        select r from BbBloodRequest r
        left join fetch r.patient p
        left join fetch r.ipAdmission a
        where r.id = :id
        """)
    Optional<BbBloodRequest> findDetailedById(@Param("id") Long id);

    @Query("""
        select r from BbBloodRequest r
        left join fetch r.patient p
        left join fetch r.ipAdmission a
        where (:query is null or trim(:query) = ''
               or lower(r.requestCode) like lower(concat('%', :query, '%'))
               or lower(r.patientName) like lower(concat('%', :query, '%'))
               or lower(coalesce(r.pmrn, '')) like lower(concat('%', :query, '%'))
               or lower(coalesce(r.ipid, '')) like lower(concat('%', :query, '%'))
               or lower(coalesce(r.opid, '')) like lower(concat('%', :query, '%')))
          and (:status is null or upper(:status) = 'ALL' or upper(r.status) = upper(:status))
        order by r.requestDateTime desc, r.id desc
        """)
    List<BbBloodRequest> search(
        @Param("query") String query,
        @Param("status") String status
    );
}
