package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LearningPlanDto {

    private Long childId;
    private String requestedBy;
    private String role;
    private int averageProgress;
    private int averageMastery;
    private List<CompetenceDto> weakCompetences;
    private List<LearningPlanItemDto> courses;
    private String recommendation;
}