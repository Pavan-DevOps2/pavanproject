package com.hospital.management.repository;

import com.hospital.management.entity.OtRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OtRoomRepository extends JpaRepository<OtRoom, Long> {
    Optional<OtRoom> findByRoomCodeIgnoreCase(String roomCode);
    boolean existsByRoomCodeIgnoreCase(String roomCode);
    boolean existsByRoomNameIgnoreCase(String roomName);

    @Query("""
        select r from OtRoom r
        where (:activeOnly = false or r.active = true)
          and (:q is null or trim(:q) = ''
               or lower(r.roomCode) like lower(concat('%', :q, '%'))
               or lower(r.roomName) like lower(concat('%', :q, '%'))
               or lower(coalesce(r.specialty, '')) like lower(concat('%', :q, '%')))
        order by r.roomCode asc
        """)
    List<OtRoom> search(@Param("q") String q, @Param("activeOnly") boolean activeOnly);
}
