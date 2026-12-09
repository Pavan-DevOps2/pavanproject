package com.hospital.management.repository;

import com.hospital.management.entity.LabResultValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LabResultValueRepository extends JpaRepository<LabResultValue, Long> {
    List<LabResultValue> findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(Long labOrderTestId);

    @Query("""
        select rv from LabResultValue rv
        where rv.labOrderTest.id in :orderTestIds
          and upper(coalesce(rv.abnormalFlag, 'NORMAL')) in ('CRITICAL_LOW', 'CRITICAL_HIGH')
        order by rv.labOrderTest.id asc, rv.displayOrder asc, rv.id asc
        """)
    List<LabResultValue> findCriticalValuesForOrderTests(@Param("orderTestIds") Collection<Long> orderTestIds);
}
