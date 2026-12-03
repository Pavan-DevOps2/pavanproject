package com.hospital.management.repository;

import com.hospital.management.entity.LabTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    @Query("select t from LabTest t join fetch t.department left join fetch t.defaultSampleType")
    List<LabTest> findAllWithDepartment();
    Optional<LabTest> findByTestCodeIgnoreCase(String testCode);

    boolean existsByTestCodeIgnoreCase(String testCode);

    boolean existsByTestCodeIgnoreCaseAndIdNot(String testCode, Long id);

    boolean existsByDepartmentId(Long departmentId);

    boolean existsByDefaultSampleTypeId(Long sampleTypeId);

    @Query("select t from LabTest t join fetch t.department left join fetch t.defaultSampleType where t.id = :id")
    Optional<LabTest> findDetailedById(@Param("id") Long id);

    @Query(
        value = """
            select t from LabTest t
            join fetch t.department d
            left join fetch t.defaultSampleType s
            where (:active is null or t.active = :active)
              and (:departmentId is null or d.id = :departmentId)
              and (:category is null or lower(coalesce(t.testCategory, '')) = lower(:category))
              and (:testType is null or upper(t.testType) = upper(:testType))
              and (:search is null
                   or lower(t.testCode) like lower(concat('%', :search, '%'))
                   or lower(t.testName) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(t) from LabTest t
            where (:active is null or t.active = :active)
              and (:departmentId is null or t.department.id = :departmentId)
              and (:category is null or lower(coalesce(t.testCategory, '')) = lower(:category))
              and (:testType is null or upper(t.testType) = upper(:testType))
              and (:search is null
                   or lower(t.testCode) like lower(concat('%', :search, '%'))
                   or lower(t.testName) like lower(concat('%', :search, '%')))
            """
    )
    Page<LabTest> search(
        @Param("search") String search,
        @Param("departmentId") Long departmentId,
        @Param("category") String category,
        @Param("testType") String testType,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
