package com.hospital.management.repository;

import com.hospital.management.entity.ServiceMaster;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceMasterRepository extends JpaRepository<ServiceMaster, Long> {
    Optional<ServiceMaster> findByCodeIgnoreCase(String code);

    Optional<ServiceMaster> findByLabTestId(Long labTestId);

    Optional<ServiceMaster> findByRadiologyStudyId(Long radiologyStudyId);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("select distinct s.feeType from ServiceMaster s where s.feeType is not null and trim(s.feeType) <> '' order by s.feeType asc")
    List<String> findDistinctFeeTypes();

    @Query("select s from ServiceMaster s join fetch s.category left join fetch s.labTest left join fetch s.radiologyStudy where s.id = :id")
    Optional<ServiceMaster> findDetailedById(@Param("id") Long id);

    @Query(
        value = """
            select s from ServiceMaster s
            join fetch s.category c
            left join fetch s.labTest lt
            left join fetch s.radiologyStudy rs
            where (:active is null or s.active = :active)
              and (:categoryId is null or c.id = :categoryId)
              and (:feeType is null or upper(s.feeType) = upper(:feeType))
              and (:search is null
                   or lower(s.code) like lower(concat('%', :search, '%'))
                   or lower(s.name) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(s) from ServiceMaster s
            where (:active is null or s.active = :active)
              and (:categoryId is null or s.category.id = :categoryId)
              and (:feeType is null or upper(s.feeType) = upper(:feeType))
              and (:search is null
                   or lower(s.code) like lower(concat('%', :search, '%'))
                   or lower(s.name) like lower(concat('%', :search, '%')))
            """
    )
    Page<ServiceMaster> search(
        @Param("search") String search,
        @Param("categoryId") Long categoryId,
        @Param("feeType") String feeType,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
