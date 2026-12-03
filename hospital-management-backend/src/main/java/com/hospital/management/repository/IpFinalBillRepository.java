package com.hospital.management.repository;

import com.hospital.management.entity.IpFinalBill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IpFinalBillRepository extends JpaRepository<IpFinalBill, Long> {
    @Query("select max(b.billNo) from IpFinalBill b where b.billNo like concat(:prefix, '%')")
    Optional<String> findMaxBillNoByPrefix(@Param("prefix") String prefix);

    List<IpFinalBill> findByIpAdmissionIdOrderByIdDesc(Long admissionId);

    @Query("select b from IpFinalBill b join fetch b.patient join fetch b.ipAdmission where b.id = :id")
    Optional<IpFinalBill> findDetailedById(@Param("id") Long id);

    @Query("""
        select b from IpFinalBill b
        join fetch b.ipAdmission a
        join fetch b.patient p
        left join fetch p.addressRecord
        where (:fromDate is null or b.billDate >= :fromDate)
          and (:toDate is null or b.billDate <= :toDate)
        order by b.billDate desc, b.id desc
        """)
    List<IpFinalBill> findForBillingReport(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate
    );

    @Query(
        value = """
            select b from IpFinalBill b
            join fetch b.patient p
            join fetch b.ipAdmission a
            where (:search is null
                   or lower(b.billNo) like lower(concat('%', :search, '%'))
                   or lower(b.ipid) like lower(concat('%', :search, '%'))
                   or lower(p.pmrn) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(b) from IpFinalBill b
            join b.patient p
            where (:search is null
                   or lower(b.billNo) like lower(concat('%', :search, '%'))
                   or lower(b.ipid) like lower(concat('%', :search, '%'))
                   or lower(p.pmrn) like lower(concat('%', :search, '%'))
                   or lower(p.firstName) like lower(concat('%', :search, '%'))
                   or lower(p.lastName) like lower(concat('%', :search, '%')))
            """
    )
    Page<IpFinalBill> search(@Param("search") String search, Pageable pageable);
}
