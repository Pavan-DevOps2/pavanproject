package com.hospital.management.repository;

import com.hospital.management.entity.BbDonor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbDonorRepository extends JpaRepository<BbDonor, Long> {
    @Query("select max(d.donorCode) from BbDonor d where d.donorCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByDonorCode(String donorCode);

    @Query("""
        select d from BbDonor d
        where (:query is null or trim(:query) = ''
               or lower(d.donorCode) like lower(concat('%', :query, '%'))
               or lower(d.fullName) like lower(concat('%', :query, '%'))
               or lower(d.mobileNumber) like lower(concat('%', :query, '%'))
               or lower(d.bloodGroup) like lower(concat('%', :query, '%')))
          and (:bloodGroup is null or trim(:bloodGroup) = '' or upper(d.bloodGroup) = upper(:bloodGroup))
          and (:deferralStatus is null or upper(:deferralStatus) = 'ALL' or upper(d.deferralStatus) = upper(:deferralStatus))
        order by d.id desc
        """)
    List<BbDonor> search(
        @Param("query") String query,
        @Param("bloodGroup") String bloodGroup,
        @Param("deferralStatus") String deferralStatus
    );
}
