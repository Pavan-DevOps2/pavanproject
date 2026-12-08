package com.hospital.management.repository;

import com.hospital.management.entity.BbBloodReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbBloodReturnRepository extends JpaRepository<BbBloodReturn, Long> {
    @Query("select max(r.returnCode) from BbBloodReturn r where r.returnCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByReturnCode(String returnCode);

    @Query("""
        select rt from BbBloodReturn rt
        join fetch rt.bloodIssue i
        join fetch i.bloodRequest rq
        join fetch i.componentUnit u
        where (:query is null or trim(:query) = ''
               or lower(rt.returnCode) like lower(concat('%', :query, '%'))
               or lower(i.issueCode) like lower(concat('%', :query, '%'))
               or lower(u.componentBagNumber) like lower(concat('%', :query, '%'))
               or lower(rq.patientName) like lower(concat('%', :query, '%')))
        order by rt.returnDateTime desc, rt.id desc
        """)
    List<BbBloodReturn> search(@Param("query") String query);
}
