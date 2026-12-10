package com.example.consultation_service.dto;

// Une compétence de l'enfant, telle que renvoyée par cours-service
public record CompetenceDto(Long id, Long childId, String name, int mastery) {}