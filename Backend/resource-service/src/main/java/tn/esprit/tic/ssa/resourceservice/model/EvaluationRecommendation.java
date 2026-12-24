package tn.esprit.tic.ssa.resourceservice.model;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "evaluation_recommendations")
public class EvaluationRecommendation {

    @Id
    private String id;

    private Long childId;
    private Long evaluationId;
    private Long courseId;
    private int score;
    private String priority;
    private List<String> resourceIds;
    private LocalDateTime createdAt;
}