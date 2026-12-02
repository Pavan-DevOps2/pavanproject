package com.hospital.management.repository;

import com.hospital.management.entity.OpDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OpDepartmentRepository extends JpaRepository<OpDepartment, Long> {
    boolean existsByNameIgnoreCase(String name);

    Optional<OpDepartment> findByNameIgnoreCase(String name);

    List<OpDepartment> findAllByOrderByNameAsc();

    List<OpDepartment> findByActiveTrueOrderByNameAsc();
}
