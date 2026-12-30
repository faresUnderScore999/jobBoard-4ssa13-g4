package com.example.event_server.repository;

import com.example.event_server.entity.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventTypeRepository extends JpaRepository<EventType, Long> {
    java.util.Optional<EventType> findFirstByNameOrderByIdAsc(String name);
}