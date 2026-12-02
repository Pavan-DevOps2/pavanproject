package com.hospital.management.repository;

import com.hospital.management.entity.OpBill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface OpBillRepository extends JpaRepository<OpBill, Long> {
    @Query("select max(b.billNo) from OpBill b where b.billNo like concat(:prefix, '%')")
    Optional<String> findMaxBillNoByPrefix(@Param("prefix") String prefix);

    @Query("select b from OpBill b join fetch b.patient left join fetch b.consultation where b.id = :id")
    Optional<OpBill> findDetailedById(@Param("id") Long id);

    @Query(
        value = """
            select b from OpBill b
            join fetch b.patient p
            left join fetch b.consultation c
            where (:status is null or b.status = :status)
              and (:fromDate is null or b.billDate >= :fromDate)
              and (:toDate is null or b.billDate <= :toDate)
              and (:search is null
                   or lower(b.billNo) like lower(concat('%', :search, '%'))
                   or lower(b.pmrn) like lower(concat('%', :search, '%'))
                   or lower(coalesce(b.opid, '')) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(b) from OpBill b
            join b.patient p
            where (:status is null or b.status = :status)
              and (:fromDate is null or b.billDate >= :fromDate)
              and (:toDate is null or b.billDate <= :toDate)
              and (:search is null
                   or lower(b.billNo) like lower(concat('%', :search, '%'))
                   or lower(b.pmrn) like lower(concat('%', :search, '%'))
                   or lower(coalesce(b.opid, '')) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """
    )
    Page<OpBill> search(
        @Param("search") String search,
        @Param("status") String status,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        Pageable pageable
    );
}
