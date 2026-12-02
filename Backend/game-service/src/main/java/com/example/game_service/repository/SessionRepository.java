package com.example.game_service.repository;

import com.example.game_service.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByGameId(Long gameId);

    void deleteByGameId(Long gameId);
}
