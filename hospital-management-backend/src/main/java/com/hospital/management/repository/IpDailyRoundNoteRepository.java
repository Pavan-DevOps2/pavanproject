package com.hospital.management.repository;

import com.hospital.management.entity.IpDailyRoundNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IpDailyRoundNoteRepository extends JpaRepository<IpDailyRoundNote, Long> {
    List<IpDailyRoundNote> findByIpidInOrderByRoundDateTimeDescIdDesc(Collection<String> ipids);
    @Query("select max(r.roundCode) from IpDailyRoundNote r where r.roundCode like concat(:prefix, '%')")
    Optional<String> findMaxRoundCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByRoundCode(String roundCode);

    @Query("""
        select r from IpDailyRoundNote r
        join fetch r.ipAdmission a
        join fetch a.patient p
        where (:ipid is null or trim(:ipid) = '' or upper(r.ipid) = upper(:ipid))
          and (:wardName is null or trim(:wardName) = '' or upper(a.wardName) = upper(:wardName))
        order by r.roundDateTime desc, r.id desc
        """)
    List<IpDailyRoundNote> search(@Param("ipid") String ipid, @Param("wardName") String wardName);
}
