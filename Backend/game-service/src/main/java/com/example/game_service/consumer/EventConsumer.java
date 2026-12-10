package com.example.game_service.consumer;

import com.example.game_service.config.RabbitMQConfig;
import com.example.game_service.dto.GameActivationRequest;
import com.example.game_service.service.GameService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class EventConsumer {

    private final GameService gameService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public EventConsumer(GameService gameService) {
        this.gameService = gameService;
    }

    @RabbitListener(queues = RabbitMQConfig.EVENT_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION  ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }

    @RabbitListener(queues = RabbitMQConfig.GAME_ACTIVATION_QUEUE)
    public void handleGameActivation(String message) {
        try {
            GameActivationRequest request = objectMapper.readValue(message, GameActivationRequest.class);
            gameService.activateGames(request.gameIds());
            System.out.println("Games activated via RabbitMQ: " + request.gameIds());
        } catch (Exception e) {
            System.err.println("Failed to process game activation message: " + e.getMessage());
        }
    }
}