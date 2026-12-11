package com.hospital.management.repository;

import com.hospital.management.entity.OtProcedureMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OtProcedureMasterRepository extends JpaRepository<OtProcedureMaster, Long> {
    Optional<OtProcedureMaster> findByProcedureCodeIgnoreCase(String procedureCode);
    boolean existsByProcedureCodeIgnoreCase(String procedureCode);

    @Query("""
        select p from OtProcedureMaster p
        where (:activeOnly = false or p.active = true)
          and (:specialty is null or trim(:specialty) = '' or lower(p.specialty) = lower(:specialty))
          and (:q is null or trim(:q) = ''
               or lower(p.procedureCode) like lower(concat('%', :q, '%'))
               or lower(p.name) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.icdPcsCode, '')) like lower(concat('%', :q, '%')))
        order by p.specialty asc, p.name asc
        """)
    List<OtProcedureMaster> search(
        @Param("q") String q,
        @Param("specialty") String specialty,
        @Param("activeOnly") boolean activeOnly
    );
}
