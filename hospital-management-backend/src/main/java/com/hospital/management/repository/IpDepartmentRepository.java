package com.hospital.management.repository;

import com.hospital.management.entity.IpDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IpDepartmentRepository extends JpaRepository<IpDepartment, Long> {
    boolean existsByNameIgnoreCase(String name);

    Optional<IpDepartment> findByNameIgnoreCase(String name);

    List<IpDepartment> findAllByOrderByNameAsc();
}
