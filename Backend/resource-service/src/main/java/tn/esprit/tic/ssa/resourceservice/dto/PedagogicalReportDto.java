package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PedagogicalReportDto {

    private Long childId;

    private String requestedBy;

    private int totalEvaluations;
    private int totalGameSessions;

    private Double averageEvaluationScore;
    private Double averageGameScore;
    private Double globalScore;

    private String performanceLevel;

    private List<String> strengths;
    private List<String> difficulties;

    private List<RecommendationDto> recommendedResources;

    private String recommendation;
}