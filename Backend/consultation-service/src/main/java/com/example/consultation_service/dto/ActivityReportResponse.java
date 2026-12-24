package com.example.consultation_service.dto;

import java.time.LocalDateTime;

public record ActivityReportResponse(
        String childId,
        LocalDateTime since,
        int sessionsCount,
        int distinctGames,
        int averageScore,
        String trend,
        String comment
) {
}