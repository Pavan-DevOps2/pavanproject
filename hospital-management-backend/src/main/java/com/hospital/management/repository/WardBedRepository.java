package com.hospital.management.repository;

import com.hospital.management.entity.WardBed;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WardBedRepository extends JpaRepository<WardBed, Long> {
    Optional<WardBed> findByWardNameAndBedNumber(String wardName, String bedNumber);

    Optional<WardBed> findByBedNumber(String bedNumber);

    Optional<WardBed> findByBedNumberIgnoreCase(String bedNumber);

    boolean existsByBedNumberIgnoreCase(String bedNumber);

    List<WardBed> findByWardNameIgnoreCase(String wardName);

    List<WardBed> findAllByOrderByWardNameAscBedNumberAsc();
}
