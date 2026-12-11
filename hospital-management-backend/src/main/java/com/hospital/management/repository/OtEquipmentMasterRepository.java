package com.hospital.management.repository;

import com.hospital.management.entity.OtEquipmentMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OtEquipmentMasterRepository extends JpaRepository<OtEquipmentMaster, Long> {
    Optional<OtEquipmentMaster> findByEquipmentCodeIgnoreCase(String equipmentCode);
    boolean existsByEquipmentCodeIgnoreCase(String equipmentCode);

    @Query("""
        select e from OtEquipmentMaster e
        where (:activeOnly = false or e.active = true)
          and (:category is null or trim(:category) = '' or upper(e.category) = upper(:category))
          and (:q is null or trim(:q) = ''
               or lower(e.equipmentCode) like lower(concat('%', :q, '%'))
               or lower(e.name) like lower(concat('%', :q, '%')))
        order by e.category asc, e.name asc
        """)
    List<OtEquipmentMaster> search(
        @Param("q") String q,
        @Param("category") String category,
        @Param("activeOnly") boolean activeOnly
    );
}
