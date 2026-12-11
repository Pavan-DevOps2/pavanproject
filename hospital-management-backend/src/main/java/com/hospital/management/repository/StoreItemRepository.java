package com.hospital.management.repository;

import com.hospital.management.entity.StoreItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StoreItemRepository extends JpaRepository<StoreItem, Long> {
    Optional<StoreItem> findByItemCodeIgnoreCase(String itemCode);
    Optional<StoreItem> findByMedicineId(Long medicineId);
    boolean existsByItemCodeIgnoreCase(String itemCode);

    @Query("""
        select i from StoreItem i
        where upper(i.itemGroup) <> 'MEDICINE'
          and (:activeOnly = false or i.active = true)
          and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
          and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
               or lower(i.name) like lower(concat('%', :q, '%'))
               or lower(coalesce(i.genericOrSpec, '')) like lower(concat('%', :q, '%'))
               or lower(i.category) like lower(concat('%', :q, '%')))
        order by i.name asc, i.id asc
        """)
    List<StoreItem> searchList(
        @Param("q") String q,
        @Param("itemGroup") String itemGroup,
        @Param("activeOnly") boolean activeOnly
    );

    @Query(
        value = """
            select i from StoreItem i
            where upper(i.itemGroup) <> 'MEDICINE'
              and (:activeOnly = false or i.active = true)
              and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(i.genericOrSpec, '')) like lower(concat('%', :q, '%'))
                   or lower(i.category) like lower(concat('%', :q, '%')))
            order by i.name asc, i.id asc
            """,
        countQuery = """
            select count(i.id) from StoreItem i
            where upper(i.itemGroup) <> 'MEDICINE'
              and (:activeOnly = false or i.active = true)
              and (:itemGroup is null or :itemGroup = '' or upper(i.itemGroup) = upper(:itemGroup))
              and (:q = '' or lower(i.itemCode) like lower(concat('%', :q, '%'))
                   or lower(i.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(i.genericOrSpec, '')) like lower(concat('%', :q, '%'))
                   or lower(i.category) like lower(concat('%', :q, '%')))
            """
    )
    Page<StoreItem> searchPage(
        @Param("q") String q,
        @Param("itemGroup") String itemGroup,
        @Param("activeOnly") boolean activeOnly,
        Pageable pageable
    );
}
