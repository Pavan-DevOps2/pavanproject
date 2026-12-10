package com.hospital.management.repository;

import com.hospital.management.entity.IpSpecialistReferral;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IpSpecialistReferralRepository extends JpaRepository<IpSpecialistReferral, Long> {
    @Query("select max(r.referralCode) from IpSpecialistReferral r where r.referralCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByReferralCode(String referralCode);

    @Query("""
        select r from IpSpecialistReferral r
        join fetch r.ipAdmission a
        join fetch a.patient p
        where (:ipid is null or trim(:ipid) = '' or upper(r.ipid) = upper(:ipid))
        order by r.createdAt desc, r.id desc
        """)
    List<IpSpecialistReferral> findByIpidWithAdmission(@Param("ipid") String ipid);
}
