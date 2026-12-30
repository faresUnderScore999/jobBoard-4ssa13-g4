package com.example.cours_service.messaging;

import com.example.cours_service.config.RabbitConfig;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.domain.CourseAssignment;
import com.example.cours_service.domain.EvaluationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Producteur RabbitMQ de cours-service
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // A1 : évaluation terminée -> resource-service prépare des ressources adaptées
    public void publishEvaluationCompleted(EvaluationResult result, Long courseId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", UUID.randomUUID().toString());
        body.put("evaluationId", result.getEvaluationId());
        body.put("childId", result.getChildId());
        body.put("courseId", courseId);
        body.put("score", result.getScore());
        send(RabbitConfig.EVALUATION_EXCHANGE, RabbitConfig.RK_EVAL_COMPLETED, body, "application/json");
    }

    // A2 : palier franchi
    public Publication publishLevelChanged(Competence competence, int oldLevel, int newLevel) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("childId", competence.getChildId());
        body.put("competenceId", competence.getId());
        body.put("name", competence.getName());
        body.put("oldLevel", oldLevel);
        body.put("newLevel", newLevel);
        return send(RabbitConfig.EXCHANGE, RabbitConfig.RK_LEVEL_CHANGED, body, "text/plain");
    }

    // A2 (suite) : game-service active les jeux du nouveau palier
    public Publication publishGameActivation(List<Long> gameIds) {
        // exchange "" = exchange par défaut : le message va directement dans la file du même nom
        return send("", RabbitConfig.Q_GAME_ACTIVATION, Map.of("gameIds", gameIds), "text/plain");
    }

    // A3 : cours affecté à un enfant (prévu pour event-server)
    public Publication publishCourseAssigned(CourseAssignment assignment) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("assignmentId", assignment.getId());
        body.put("courseId", assignment.getCourseId());
        body.put("childId", assignment.getChildId());
        return send(RabbitConfig.EXCHANGE, RabbitConfig.RK_COURSE_ASSIGNED, body, "text/plain");
    }

    // resource-service attend du application/json ; game-service lit une String (text/plain)
    // si RabbitMQ est arrêté, la donnée reste enregistrée et l'erreur est visible dans les logs
    public record Publication(String exchange, String routingKey, String json, boolean sent) {}

    private Publication send(String exchange, String routingKey, Map<String, Object> body, String contentType) {
        String json = mapper.writeValueAsString(body);
        try {
            rabbitTemplate.send(exchange, routingKey, MessageBuilder
                    .withBody(json.getBytes(StandardCharsets.UTF_8))
                    .setContentType(contentType)
                    .setContentEncoding("UTF-8")
                    .build());
            log.info("[cours] publié {} : {}", routingKey, json);
            return new Publication(exchange, routingKey, json, true);
        } catch (AmqpException e) {
            log.warn("[cours] RabbitMQ indisponible, {} non publié : {}", routingKey, json);
            return new Publication(exchange, routingKey, json, false);
        }
    }
}
