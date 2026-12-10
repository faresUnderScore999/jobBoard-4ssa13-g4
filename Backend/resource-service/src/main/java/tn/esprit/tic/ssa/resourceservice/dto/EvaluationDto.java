package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;

@Data
public class EvaluationDto {

    private Long id;
    private Long courseId;
    private String title;
    private String level;
}