package com.example.consultation_service.dto;

// Un jeu, tel que renvoyé par game-service
public record GameDto(Long id, String title, String category, int minLevel) {}