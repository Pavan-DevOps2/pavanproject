package com.hospital.management.repository;

import com.hospital.management.entity.LabDepartment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LabDepartmentRepository extends JpaRepository<LabDepartment, Long> {
    Optional<LabDepartment> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("""
        select d from LabDepartment d
        where (:active is null or d.active = :active)
          and (:search is null
               or lower(d.code) like lower(concat('%', :search, '%'))
               or lower(d.name) like lower(concat('%', :search, '%')))
        """)
    Page<LabDepartment> search(
        @Param("search") String search,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
