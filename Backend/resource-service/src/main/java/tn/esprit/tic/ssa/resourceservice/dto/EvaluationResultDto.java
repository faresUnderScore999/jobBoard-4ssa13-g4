package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class EvaluationResultDto {

    private Long id;
    private Long evaluationId;
    private Long childId;
    private int score;
    private LocalDateTime date;
    private Long competenceId;
}