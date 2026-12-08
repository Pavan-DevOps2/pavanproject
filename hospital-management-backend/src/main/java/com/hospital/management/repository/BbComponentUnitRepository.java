package com.hospital.management.repository;

import com.hospital.management.entity.BbComponentUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BbComponentUnitRepository extends JpaRepository<BbComponentUnit, Long> {
    @Query("select max(u.componentBagNumber) from BbComponentUnit u where u.componentBagNumber like concat(:prefix, '%')")
    Optional<String> findMaxBagCodeByPrefix(@Param("prefix") String prefix);

    boolean existsByComponentBagNumberIgnoreCase(String bagNumber);

    Optional<BbComponentUnit> findByComponentBagNumberIgnoreCase(String bagNumber);

    List<BbComponentUnit> findByCollectionId(Long collectionId);

    @Query("""
        select u from BbComponentUnit u
        left join fetch u.collection c
        where (:query is null or trim(:query) = ''
               or lower(u.componentBagNumber) like lower(concat('%', :query, '%'))
               or lower(coalesce(u.parentBagNumber, '')) like lower(concat('%', :query, '%'))
               or lower(coalesce(u.reservedRequestCode, '')) like lower(concat('%', :query, '%')))
          and (:bloodGroup is null or trim(:bloodGroup) = '' or upper(u.bloodGroup) = upper(:bloodGroup))
          and (:componentType is null or upper(:componentType) = 'ALL' or upper(u.componentType) = upper(:componentType))
          and (:stockStatus is null or upper(:stockStatus) = 'ALL' or upper(u.stockStatus) = upper(:stockStatus))
        order by u.expiryDateTime asc, u.id desc
        """)
    List<BbComponentUnit> search(
        @Param("query") String query,
        @Param("bloodGroup") String bloodGroup,
        @Param("componentType") String componentType,
        @Param("stockStatus") String stockStatus
    );
}
