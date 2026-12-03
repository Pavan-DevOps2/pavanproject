package com.hospital.management.repository;

import com.hospital.management.entity.AppPermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppPermissionRepository extends JpaRepository<AppPermission, Long> {
    Optional<AppPermission> findByCodeIgnoreCase(String code);

    List<AppPermission> findAllByOrderByModuleAscCodeAsc();
}
