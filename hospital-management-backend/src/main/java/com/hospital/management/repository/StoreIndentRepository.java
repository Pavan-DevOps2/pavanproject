package com.hospital.management.repository;

import com.hospital.management.entity.StoreIndent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface StoreIndentRepository extends JpaRepository<StoreIndent, Long> {
    boolean existsByIndentNoIgnoreCase(String indentNo);

    @Query("select max(i.indentNo) from StoreIndent i where i.indentNo like concat(:prefix, '%')")
    Optional<String> findMaxIndentNoByPrefix(@Param("prefix") String prefix);

    long countByStatusIn(java.util.Collection<String> statuses);

    @Query("""
        select i from StoreIndent i
        join fetch i.requestingStore req
        join fetch i.supplyingStore sup
        left join fetch i.items it
        left join fetch it.item
        where i.id = :id
        """)
    Optional<StoreIndent> findByIdDetailed(@Param("id") Long id);

    @Query(
        value = """
            select i from StoreIndent i
            join fetch i.requestingStore req
            join fetch i.supplyingStore sup
            where (:requestingStoreId is null or req.id = :requestingStoreId)
              and (:supplyingStoreId is null or sup.id = :supplyingStoreId)
              and (:status is null or :status = '' or upper(i.status) = upper(:status))
              and (:q = '' or lower(i.indentNo) like lower(concat('%', :q, '%'))
                   or lower(req.storeName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(i.ipid, '')) like lower(concat('%', :q, '%')))
            order by i.requestedAt desc, i.id desc
            """,
        countQuery = """
            select count(i.id) from StoreIndent i
            join i.requestingStore req
            join i.supplyingStore sup
            where (:requestingStoreId is null or req.id = :requestingStoreId)
              and (:supplyingStoreId is null or sup.id = :supplyingStoreId)
              and (:status is null or :status = '' or upper(i.status) = upper(:status))
              and (:q = '' or lower(i.indentNo) like lower(concat('%', :q, '%'))
                   or lower(req.storeName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(i.ipid, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<StoreIndent> search(
        @Param("requestingStoreId") Long requestingStoreId,
        @Param("supplyingStoreId") Long supplyingStoreId,
        @Param("status") String status,
        @Param("q") String q,
        Pageable pageable
    );
}
