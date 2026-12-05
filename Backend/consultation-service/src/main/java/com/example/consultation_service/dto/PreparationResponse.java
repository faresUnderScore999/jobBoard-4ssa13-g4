package com.example.consultation_service.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PreparationResponse(
        UUID appointmentId,
        String childId,
        String specialist,
        LocalDateTime startAt,
        int averageMastery,
        List<String> weakCompetences,
        List<String> strongCompetences,
        String advice
) {}