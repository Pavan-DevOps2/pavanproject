package com.hospital.management.repository;

import com.hospital.management.entity.RadiologyOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RadiologyOrderItemRepository extends JpaRepository<RadiologyOrderItem, Long> {
    @Query("""
        select i from RadiologyOrderItem i
        join fetch i.study s
        where i.radOrder.id in :orderIds
        order by i.id asc
        """)
    List<RadiologyOrderItem> findByOrderIds(@Param("orderIds") List<Long> orderIds);

    @Query("""
        select i from RadiologyOrderItem i
        join fetch i.radOrder o
        join fetch o.patient p
        join fetch i.study s
        where i.id = :id
        """)
    Optional<RadiologyOrderItem> findDetailedById(@Param("id") Long id);

    List<RadiologyOrderItem> findByRadOrderIdOrderByIdAsc(Long radOrderId);
}
