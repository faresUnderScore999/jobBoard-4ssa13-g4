package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LearningPlanItemDto {

    private Long courseId;
    private String courseTitle;
    private int progress;
    private String priority;
    private List<RecommendationDto> resources;
}