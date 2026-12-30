package com.example.event_server.repository;

import com.example.event_server.entity.Event;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    boolean existsByCourseAssignmentId(Long assignmentId);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "linkedCourseIds")
    Optional<Event> findByCourseAssignmentId(Long assignmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> lockForRegistration(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds
            WHERE e.startAt >= :now
              AND NOT EXISTS (SELECT r.id FROM Registration r WHERE r.event = e
                  AND r.userId = :childId AND UPPER(TRIM(r.status)) NOT IN ('CANCELLED', 'CANCELED', 'DELETED'))
              AND e.capacity > (SELECT COUNT(r) FROM Registration r WHERE r.event = e
                  AND UPPER(TRIM(r.status)) NOT IN ('CANCELLED', 'CANCELED', 'DELETED'))
            ORDER BY e.startAt, e.id
            """)
    List<Event> findAvailable(@Param("childId") String childId, @Param("now") LocalDateTime now);

    @Query("""
            SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds
            WHERE :gameId MEMBER OF e.linkedGameIds ORDER BY e.startAt, e.id
            """)
    List<Event> findByGameId(@Param("gameId") Long gameId);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM event_linked_games WHERE game_id = :gameId)", nativeQuery = true)
    boolean existsByGameId(@Param("gameId") Long gameId);

    @Modifying
    @Query(value = "DELETE FROM event_linked_games WHERE game_id = :gameId", nativeQuery = true)
    int unlinkGame(@Param("gameId") Long gameId);

    List<Event> findByEventTypeId(Long eventTypeId);

    @Query("SELECT e FROM Event e LEFT JOIN FETCH e.linkedGameIds WHERE e.id = :id")
    Optional<Event> findByIdWithLinkedGames(@Param("id") Long id);

    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds")
    List<Event> findAllWithLinkedGames();

    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds WHERE e.eventTypeId = :eventTypeId")
    List<Event> findByEventTypeIdWithLinkedGames(@Param("eventTypeId") Long eventTypeId);
}