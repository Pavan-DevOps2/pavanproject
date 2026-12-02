package com.hospital.management.repository;

import com.hospital.management.entity.AppRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppRoleRepository extends JpaRepository<AppRole, Long> {
    Optional<AppRole> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<AppRole> findAllByOrderByIdAsc();
}
