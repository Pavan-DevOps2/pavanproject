package com.hospital.management.repository;

import com.hospital.management.entity.IpWard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IpWardRepository extends JpaRepository<IpWard, Long> {
    boolean existsByWardNameIgnoreCase(String wardName);

    List<IpWard> findAllByOrderByWardNameAsc();
}
