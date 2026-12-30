package com.example.event_server.producer;

import com.example.event_server.config.RabbitMQConfig;
import com.example.event_server.dto.GameActivationMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class EventProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public EventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendGameActivation(Long eventId, java.util.List<Long> gameIds) {
        try {
            GameActivationMessage message = new GameActivationMessage(eventId, gameIds);
            String json = objectMapper.writeValueAsString(message);
            // propagation du jeton Keycloak dans l'appel asynchrone (en-tête du message) :
            // lu dans la requête, car /events/events/** est contrôlé par la gateway et non par ce service
            String bearer = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request
                    ? request.getRequest().getHeader(HttpHeaders.AUTHORIZATION) : null;
            rabbitTemplate.convertAndSend(RabbitMQConfig.GAME_ACTIVATION_QUEUE, (Object) json, m -> {
                if (bearer != null) {
                    m.getMessageProperties().setHeader(HttpHeaders.AUTHORIZATION, bearer);
                }
                return m;
            });
            System.out.println("Game activation sent to RabbitMQ: " + json);
        } catch (Exception e) {
            System.err.println("Failed to send game activation message: " + e.getMessage());
        }
    }
}