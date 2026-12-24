package com.example.consultation_service.dto;

import com.example.consultation_service.entity.ConsultationMode;
import com.example.consultation_service.entity.Specialty;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record RecommendationResponse(
        String childId,
        Specialty recommendedSpecialty,
        String priority,
        List<String> reasons,
        List<SpecialistSummary> availableSpecialists
) {
    public record SpecialistSummary(UUID id, String name, Set<ConsultationMode> modes) {}
}