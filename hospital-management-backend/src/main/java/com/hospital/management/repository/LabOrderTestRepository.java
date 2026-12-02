package com.hospital.management.repository;

import com.hospital.management.entity.LabOrderTest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabOrderTestRepository extends JpaRepository<LabOrderTest, Long> {
    @Query("select ot from LabOrderTest ot join fetch ot.labTest where ot.labOrder.id = :orderId order by ot.id asc")
    List<LabOrderTest> findByLabOrderIdOrdered(@Param("orderId") Long orderId);

    @Query("""
        select ot from LabOrderTest ot
        join fetch ot.labOrder o
        join fetch o.patient p
        join fetch ot.labTest t
        where ot.id = :id
        """)
    Optional<LabOrderTest> findDetailedById(@Param("id") Long id);
}
