package com.hospital.management.repository;

import com.hospital.management.entity.AppLoginAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppLoginAuditRepository extends JpaRepository<AppLoginAudit, Long> {
    @Query("""
        select a from AppLoginAudit a
        where (:search is null or lower(a.username) like lower(concat('%', :search, '%')))
          and (:status is null or a.status = :status)
        order by a.eventTime desc, a.id desc
        """)
    Page<AppLoginAudit> search(
        @Param("search") String search,
        @Param("status") String status,
        Pageable pageable
    );
}
