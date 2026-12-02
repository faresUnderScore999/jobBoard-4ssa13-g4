package com.example.game_service.repository;

import com.example.game_service.model.Level;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LevelRepository extends JpaRepository<Level, Long> {
    List<Level> findByGameId(Long gameId);

    void deleteByGameId(Long gameId);
}
