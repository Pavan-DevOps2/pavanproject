package com.hospital.management.repository;

import com.hospital.management.entity.OtCaseConsumable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OtCaseConsumableRepository extends JpaRepository<OtCaseConsumable, Long> {
    @Query("""
        select c from OtCaseConsumable c
        left join fetch c.medicine m
        left join fetch c.batch b
        left join fetch c.equipment eq
        where c.surgeryCase.id = :caseId
        order by c.id asc
        """)
    List<OtCaseConsumable> findBySurgeryCaseIdDetailed(@Param("caseId") Long caseId);

    @Query("""
        select c from OtCaseConsumable c
        join fetch c.surgeryCase sc
        join fetch sc.patient p
        where c.itemType = 'IMPLANT'
        order by c.createdAt desc, c.id desc
        """)
    List<OtCaseConsumable> findAllImplants();
}
