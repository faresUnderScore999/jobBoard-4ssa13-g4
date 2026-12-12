
package tn.esprit.tic.ssa.resourceservice.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.esprit.tic.ssa.resourceservice.config.RabbitMQConfig;
import tn.esprit.tic.ssa.resourceservice.event.EvaluationCompletedEvent;
import tn.esprit.tic.ssa.resourceservice.model.EvaluationRecommendation;
import tn.esprit.tic.ssa.resourceservice.model.Level;
import tn.esprit.tic.ssa.resourceservice.repository.EvaluationRecommendationRepository;
import tn.esprit.tic.ssa.resourceservice.service.CourseRecommendationService;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EvaluationEventConsumer {

    private final EvaluationRecommendationRepository repository;
    private final CourseRecommendationService recommendationService;

    @RabbitListener(queues = RabbitMQConfig.EVALUATION_QUEUE)
    public void consume(EvaluationCompletedEvent event) {

        if (event.getEventId() == null
                || event.getEventId().isBlank()
                || event.getChildId() == null
                || event.getEvaluationId() == null
                || event.getCourseId() == null
                || event.getScore() < 0
                || event.getScore() > 100) {

            log.warn("Invalid evaluation event");
            return;
        }

        if (repository.existsById(event.getEventId())) {
            return;
        }

        Level level;
        String priority;

        if (event.getScore() < 50) {
            level = Level.FACILE;
            priority = "HAUTE";
        } else if (event.getScore() < 75) {
            level = Level.MOYEN;
            priority = "MOYENNE";
        } else {
            level = Level.DIFFICILE;
            priority = "FAIBLE";
        }

        List<String> resourceIds =
                recommendationService
                        .recommendByCourse(event.getCourseId())
                        .stream()
                        .filter(r -> r.getResource().getLevel() == level)
                        .limit(5)
                        .map(r -> r.getResource().getId())
                        .toList();

        EvaluationRecommendation recommendation =
                new EvaluationRecommendation(
                        event.getEventId(),
                        event.getChildId(),
                        event.getEvaluationId(),
                        event.getCourseId(),
                        event.getScore(),
                        priority,
                        resourceIds,
                        LocalDateTime.now()
                );

        repository.save(recommendation);

        log.info("Evaluation processed: {}", event.getEventId());
    }
}
