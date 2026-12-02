package com.hospital.management.repository;

import com.hospital.management.entity.IpWard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IpWardRepository extends JpaRepository<IpWard, Long> {
    boolean existsByWardNameIgnoreCase(String wardName);

    Optional<IpWard> findByWardNameIgnoreCase(String wardName);

    List<IpWard> findByDepartmentNameIgnoreCase(String departmentName);

    List<IpWard> findAllByOrderByWardNameAsc();
}
