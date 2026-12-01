package com.hospital.management.repository;

import com.hospital.management.entity.BulkPatientPool;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BulkPatientPoolRepository extends JpaRepository<BulkPatientPool, Long> {
}
