package com.example.event_server.consumer;

import com.example.event_server.config.RabbitMQConfig;
import com.example.event_server.repository.EventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GameDeactivationConsumer {
    private final EventRepository events;
    private final ObjectMapper mapper = new ObjectMapper();

    public GameDeactivationConsumer(EventRepository events) {
        this.events = events;
    }

    private record Deactivation(Long gameId) {}

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.GAME_DEACTIVATED_QUEUE)
    public void unlink(String json) {
        try {
            var message = mapper.readValue(json, Deactivation.class);
            if (message == null || message.gameId() == null || message.gameId() <= 0) {
                throw new AmqpRejectAndDontRequeueException("Missing or invalid gameId");
            }
            events.unlinkGame(message.gameId());
        } catch (JsonProcessingException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid game.deactivated message", ex);
        }
    }
}
