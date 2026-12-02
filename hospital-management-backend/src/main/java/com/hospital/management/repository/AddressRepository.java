package com.hospital.management.repository;

import com.hospital.management.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    Optional<Address> findByPmrn(String pmrn);

    List<Address> findByPmrnIsNullOrderByIdDesc();

    List<Address> findByPmrnIsNullAndActiveTrueOrderByLocalityAscVillageAsc();

    List<Address> findAllByOrderByIdDesc();
}
