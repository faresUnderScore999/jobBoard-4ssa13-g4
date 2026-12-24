package com.example.consultation_service.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DossierResponse(
        String childId,
        // consultation-service
        int totalAppointments,
        int completedAppointments,
        int cancelledAppointments,
        int attendanceRate,
        LocalDateTime nextAppointment,
        int followUpNotes,
        // cours-service
        List<CompetenceDto> competences,
        int averageMastery,
        // game-service
        int gameSessions,
        int averageGameScore,
        // synthèse
        String globalStatus
) {
}