package com.hospital.management.repository;

import com.hospital.management.entity.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmployeeCodeIgnoreCaseAndIdNot(String employeeCode, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByRoleId(Long roleId);

    @Query(
        value = """
            select u from AppUser u
            join fetch u.role r
            where (:active is null or u.active = :active)
              and (:roleId is null or r.id = :roleId)
              and (:search is null
                   or lower(u.username) like lower(concat('%', :search, '%'))
                   or lower(u.fullName) like lower(concat('%', :search, '%'))
                   or lower(coalesce(u.employeeCode, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(u.department, '')) like lower(concat('%', :search, '%')))
            """,
        countQuery = """
            select count(u) from AppUser u
            where (:active is null or u.active = :active)
              and (:roleId is null or u.role.id = :roleId)
              and (:search is null
                   or lower(u.username) like lower(concat('%', :search, '%'))
                   or lower(u.fullName) like lower(concat('%', :search, '%'))
                   or lower(coalesce(u.employeeCode, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(u.department, '')) like lower(concat('%', :search, '%')))
            """
    )
    Page<AppUser> search(
        @Param("search") String search,
        @Param("roleId") Long roleId,
        @Param("active") Boolean active,
        Pageable pageable
    );
}
