package com.example.game_service.model;

import jakarta.persistence.*;

@Entity
@Table(name = "game_deactivation_outbox")
public class GameDeactivation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long gameId;

    protected GameDeactivation() {}

    public GameDeactivation(Long gameId) {
        this.gameId = gameId;
    }

    public Long getGameId() {
        return gameId;
    }
}
