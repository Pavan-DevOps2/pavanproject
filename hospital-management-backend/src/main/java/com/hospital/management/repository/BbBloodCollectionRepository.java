package com.hospital.management.repository;

import com.hospital.management.entity.BbBloodCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BbBloodCollectionRepository extends JpaRepository<BbBloodCollection, Long> {
    @Query("select max(c.donationCode) from BbBloodCollection c where c.donationCode like concat(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByDonationCode(String donationCode);
    boolean existsByCollectionBagNumberIgnoreCase(String bagNumber);

    @Query("""
        select c from BbBloodCollection c
        join fetch c.donor d
        where (:query is null or trim(:query) = ''
               or lower(c.donationCode) like lower(concat('%', :query, '%'))
               or lower(c.collectionBagNumber) like lower(concat('%', :query, '%'))
               or lower(d.fullName) like lower(concat('%', :query, '%'))
               or lower(d.donorCode) like lower(concat('%', :query, '%')))
          and (:labStatus is null or upper(:labStatus) = 'ALL' or upper(c.labStatus) = upper(:labStatus))
        order by c.collectionDateTime desc, c.id desc
        """)
    List<BbBloodCollection> search(
        @Param("query") String query,
        @Param("labStatus") String labStatus
    );

    @Query("select c from BbBloodCollection c join fetch c.donor where c.id = :id")
    Optional<BbBloodCollection> findDetailedById(@Param("id") Long id);

    long countByCollectionDateTimeBetween(LocalDateTime from, LocalDateTime to);
}
