package com.example.cours_service.messaging;

import com.example.cours_service.config.RabbitConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // A1 : une évaluation est terminée
    public void publishEvaluationCompleted(Long evaluationId, Long childId, int score, Long competenceId) {
        String json = String.format(
            "{\"event\":\"evaluation.completed\",\"evaluationId\":%d,\"childId\":%d,\"score\":%d,\"competenceId\":%s}",
            evaluationId, childId, score, competenceId);
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_EVAL_COMPLETED, json);
        System.out.println("[course-eval] publié evaluation.completed : " + json);
    }

    // A2 : un palier de compétence est franchi
    public void publishCompetenceLevelChanged(Long childId, Long competenceId, String name, int oldLevel, int newLevel) {
        String json = String.format(
            "{\"event\":\"competence.level.changed\",\"childId\":%d,\"competenceId\":%d,\"name\":\"%s\",\"oldLevel\":%d,\"newLevel\":%d}",
            childId, competenceId, name, oldLevel, newLevel);
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_LEVEL_CHANGED, json);
        System.out.println("[course-eval] publié competence.level.changed : " + json);
    }
}