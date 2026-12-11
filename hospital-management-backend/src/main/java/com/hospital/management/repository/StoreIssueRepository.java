package com.hospital.management.repository;

import com.hospital.management.entity.StoreIssue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StoreIssueRepository extends JpaRepository<StoreIssue, Long> {
    boolean existsByIssueNoIgnoreCase(String issueNo);

    @Query("select max(s.issueNo) from StoreIssue s where s.issueNo like concat(:prefix, '%')")
    Optional<String> findMaxIssueNoByPrefix(@Param("prefix") String prefix);

    long countByStatus(String status);

    @Query("""
        select s from StoreIssue s
        join fetch s.fromStore f
        join fetch s.toStore t
        left join fetch s.indent ind
        left join fetch s.items it
        left join fetch it.item
        left join fetch it.sourceBatch
        where s.id = :id
        """)
    Optional<StoreIssue> findByIdDetailed(@Param("id") Long id);

    @Query("""
        select it.item.id, coalesce(sum(it.issuedQty), 0)
        from StoreIssueItem it
        join it.issue s
        where s.status = 'IN_TRANSIT'
        group by it.item.id
        """)
    List<Object[]> sumInTransitByItem();

    @Query("""
        select s.toStore.id, it.item.id, coalesce(sum(it.issuedQty), 0)
        from StoreIssueItem it
        join it.issue s
        where s.status = 'IN_TRANSIT'
        group by s.toStore.id, it.item.id
        """)
    List<Object[]> sumInTransitByStoreAndItem();

    @Query(
        value = """
            select s from StoreIssue s
            join fetch s.fromStore f
            join fetch s.toStore t
            left join fetch s.indent ind
            where (:fromStoreId is null or f.id = :fromStoreId)
              and (:toStoreId is null or t.id = :toStoreId)
              and (:status is null or :status = '' or upper(s.status) = upper(:status))
              and (:q = '' or lower(s.issueNo) like lower(concat('%', :q, '%'))
                   or lower(t.storeName) like lower(concat('%', :q, '%'))
                   or lower(f.storeName) like lower(concat('%', :q, '%')))
            order by s.dispatchedAt desc, s.id desc
            """,
        countQuery = """
            select count(s.id) from StoreIssue s
            join s.fromStore f
            join s.toStore t
            where (:fromStoreId is null or f.id = :fromStoreId)
              and (:toStoreId is null or t.id = :toStoreId)
              and (:status is null or :status = '' or upper(s.status) = upper(:status))
              and (:q = '' or lower(s.issueNo) like lower(concat('%', :q, '%'))
                   or lower(t.storeName) like lower(concat('%', :q, '%'))
                   or lower(f.storeName) like lower(concat('%', :q, '%')))
            """
    )
    Page<StoreIssue> search(
        @Param("fromStoreId") Long fromStoreId,
        @Param("toStoreId") Long toStoreId,
        @Param("status") String status,
        @Param("q") String q,
        Pageable pageable
    );
}
