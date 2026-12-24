package tn.esprit.tic.ssa.resourceservice.event;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EvaluationCompletedEvent {

    private String eventId;
    private Long evaluationId;
    private Long childId;
    private Long courseId;
    private int score;
}