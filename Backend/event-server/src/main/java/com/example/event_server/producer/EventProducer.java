package com.example.event_server.producer;

import com.example.event_server.config.RabbitMQConfig;
import com.example.event_server.dto.GameActivationMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class EventProducer {

    public static final String EVENT_QUEUE = "eventQueue";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public EventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(EVENT_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }

    public void sendGameActivation(Long eventId, java.util.List<Long> gameIds) {
        try {
            GameActivationMessage message = new GameActivationMessage(eventId, gameIds);
            String json = objectMapper.writeValueAsString(message);
            rabbitTemplate.convertAndSend(RabbitMQConfig.GAME_ACTIVATION_QUEUE, json);
            System.out.println("Game activation sent to RabbitMQ: " + json);
        } catch (Exception e) {
            System.err.println("Failed to send game activation message: " + e.getMessage());
        }
    }
}