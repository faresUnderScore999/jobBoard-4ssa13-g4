package com.example.consultation_service.dto;

import java.time.LocalDateTime;

// Une session de jeu, telle que renvoyée par game-service
public record SessionDto(Long id, String childId, int score, LocalDateTime playedAt, Long gameId, Long rewardId) {
}