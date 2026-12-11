package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyPurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PharmacyPurchaseOrderRepository extends JpaRepository<PharmacyPurchaseOrder, Long> {
    boolean existsByPoNoIgnoreCase(String poNo);

    @Query("select max(p.poNo) from PharmacyPurchaseOrder p where p.poNo like concat(:prefix, '%')")
    Optional<String> findMaxPoNoByPrefix(@Param("prefix") String prefix);

    @Query("""
        select p from PharmacyPurchaseOrder p
        join fetch p.supplier s
        join fetch p.storeLocation l
        left join fetch p.items it
        left join fetch it.medicine
        where p.id = :id
        """)
    Optional<PharmacyPurchaseOrder> findByIdDetailed(@Param("id") Long id);

    @Query(
        value = """
            select p from PharmacyPurchaseOrder p
            join fetch p.supplier s
            join fetch p.storeLocation l
            where (:status is null or :status = '' or upper(p.status) = upper(:status))
              and (:q = '' or lower(p.poNo) like lower(concat('%', :q, '%'))
                   or lower(s.name) like lower(concat('%', :q, '%')))
            order by p.poDate desc, p.id desc
            """,
        countQuery = """
            select count(p.id) from PharmacyPurchaseOrder p
            join p.supplier s
            where (:status is null or :status = '' or upper(p.status) = upper(:status))
              and (:q = '' or lower(p.poNo) like lower(concat('%', :q, '%'))
                   or lower(s.name) like lower(concat('%', :q, '%')))
            """
    )
    Page<PharmacyPurchaseOrder> search(
        @Param("status") String status,
        @Param("q") String q,
        Pageable pageable
    );
}
