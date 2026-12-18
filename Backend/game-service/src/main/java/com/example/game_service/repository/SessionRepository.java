package com.example.game_service.repository;

import com.example.game_service.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByGameId(Long gameId);

    List<Session> findByChildIdOrderByIdDesc(String childId);
    List<Session> findByChildIdAndGameIdOrderByIdDesc(String childId, Long gameId);
    Optional<Session> findByIdAndChildId(Long id, String childId);
    long deleteByIdAndChildId(Long id, String childId);

    void deleteByGameId(Long gameId);
}
