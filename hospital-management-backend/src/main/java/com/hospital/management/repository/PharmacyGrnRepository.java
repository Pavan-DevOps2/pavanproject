package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyGrn;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PharmacyGrnRepository extends JpaRepository<PharmacyGrn, Long> {
    boolean existsByGrnNoIgnoreCase(String grnNo);

    @Query("select max(g.grnNo) from PharmacyGrn g where g.grnNo like concat(:prefix, '%')")
    Optional<String> findMaxGrnNoByPrefix(@Param("prefix") String prefix);

    @Query("""
        select g from PharmacyGrn g
        left join fetch g.supplier s
        join fetch g.storeLocation l
        left join fetch g.purchaseOrder po
        left join fetch g.items it
        left join fetch it.medicine
        where g.id = :id
        """)
    Optional<PharmacyGrn> findByIdDetailed(@Param("id") Long id);

    @Query(
        value = """
            select g from PharmacyGrn g
            left join fetch g.supplier s
            join fetch g.storeLocation l
            where (:storeId is null or l.id = :storeId)
              and (:fromDate is null or g.receivedDate >= :fromDate)
              and (:toDate is null or g.receivedDate <= :toDate)
              and (:q = '' or lower(g.grnNo) like lower(concat('%', :q, '%'))
                   or lower(coalesce(g.invoiceNo, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.name, '')) like lower(concat('%', :q, '%')))
            order by g.receivedDate desc, g.id desc
            """,
        countQuery = """
            select count(g.id) from PharmacyGrn g
            left join g.supplier s
            join g.storeLocation l
            where (:storeId is null or l.id = :storeId)
              and (:fromDate is null or g.receivedDate >= :fromDate)
              and (:toDate is null or g.receivedDate <= :toDate)
              and (:q = '' or lower(g.grnNo) like lower(concat('%', :q, '%'))
                   or lower(coalesce(g.invoiceNo, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.name, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<PharmacyGrn> search(
        @Param("storeId") Long storeId,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("q") String q,
        Pageable pageable
    );

    @Query("""
        select g from PharmacyGrn g
        left join fetch g.supplier s
        join fetch g.storeLocation l
        where (:fromDate is null or g.receivedDate >= :fromDate)
          and (:toDate is null or g.receivedDate <= :toDate)
        order by g.receivedDate desc, g.id desc
        """)
    List<PharmacyGrn> findForPurchaseRegister(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate
    );
}
