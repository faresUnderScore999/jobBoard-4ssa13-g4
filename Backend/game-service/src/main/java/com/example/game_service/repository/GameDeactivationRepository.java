package com.example.game_service.repository;

import com.example.game_service.model.GameDeactivation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GameDeactivationRepository extends JpaRepository<GameDeactivation, Long> {
    List<GameDeactivation> findTop100ByOrderByIdAsc();
}
