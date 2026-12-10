package com.example.event_server.repository;

import com.example.event_server.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByEventTypeId(Long eventTypeId);

    @Query("SELECT e FROM Event e LEFT JOIN FETCH e.linkedGameIds WHERE e.id = :id")
    Optional<Event> findByIdWithLinkedGames(@Param("id") Long id);

    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds")
    List<Event> findAllWithLinkedGames();

    @Query("SELECT DISTINCT e FROM Event e LEFT JOIN FETCH e.linkedGameIds WHERE e.eventTypeId = :eventTypeId")
    List<Event> findByEventTypeIdWithLinkedGames(@Param("eventTypeId") Long eventTypeId);
}