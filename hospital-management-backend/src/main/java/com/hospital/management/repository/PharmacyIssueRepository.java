package com.hospital.management.repository;

import com.hospital.management.entity.PharmacyIssue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PharmacyIssueRepository extends JpaRepository<PharmacyIssue, Long> {
    boolean existsByIssueNoIgnoreCase(String issueNo);

    @Query("select max(i.issueNo) from PharmacyIssue i where i.issueNo like concat(:prefix, '%')")
    Optional<String> findMaxIssueNoByPrefix(@Param("prefix") String prefix);

    long countByStatus(String status);

    @Query("""
        select i from PharmacyIssue i
        join fetch i.fromStore fs
        join fetch i.toStore ts
        left join fetch i.indent ind
        left join fetch i.items it
        left join fetch it.medicine
        left join fetch it.sourceBatch
        where i.id = :id
        """)
    Optional<PharmacyIssue> findByIdDetailed(@Param("id") Long id);

    @Query(
        value = """
            select i from PharmacyIssue i
            join fetch i.fromStore fs
            join fetch i.toStore ts
            left join fetch i.indent ind
            where (:fromStoreId is null or fs.id = :fromStoreId)
              and (:toStoreId is null or ts.id = :toStoreId)
              and (:status is null or :status = '' or upper(i.status) = upper(:status))
              and (:q = '' or lower(i.issueNo) like lower(concat('%', :q, '%'))
                   or lower(ts.storeName) like lower(concat('%', :q, '%'))
                   or lower(fs.storeName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(ind.indentNo, '')) like lower(concat('%', :q, '%')))
            order by i.dispatchedAt desc, i.id desc
            """,
        countQuery = """
            select count(i.id) from PharmacyIssue i
            join i.fromStore fs
            join i.toStore ts
            left join i.indent ind
            where (:fromStoreId is null or fs.id = :fromStoreId)
              and (:toStoreId is null or ts.id = :toStoreId)
              and (:status is null or :status = '' or upper(i.status) = upper(:status))
              and (:q = '' or lower(i.issueNo) like lower(concat('%', :q, '%'))
                   or lower(ts.storeName) like lower(concat('%', :q, '%'))
                   or lower(fs.storeName) like lower(concat('%', :q, '%'))
                   or lower(coalesce(ind.indentNo, '')) like lower(concat('%', :q, '%')))
            """
    )
    Page<PharmacyIssue> search(
        @Param("fromStoreId") Long fromStoreId,
        @Param("toStoreId") Long toStoreId,
        @Param("status") String status,
        @Param("q") String q,
        Pageable pageable
    );

    @Query("""
        select it.medicine.id, coalesce(sum(it.issuedQty), 0)
        from PharmacyIssueItem it
        join it.issue iss
        where iss.status = 'IN_TRANSIT'
        group by it.medicine.id
        """)
    List<Object[]> sumInTransitByMedicine();

    @Query("""
        select iss.toStore.id, it.medicine.id, coalesce(sum(it.issuedQty), 0)
        from PharmacyIssueItem it
        join it.issue iss
        where iss.status = 'IN_TRANSIT'
        group by iss.toStore.id, it.medicine.id
        """)
    List<Object[]> sumInTransitByStoreAndMedicine();
}
