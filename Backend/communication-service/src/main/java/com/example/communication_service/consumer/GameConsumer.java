package com.example.communication_service.consumer;

import com.example.communication_service.config.RabbitMQConfig;
import com.example.communication_service.service.ExternalEventService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Consommateur des messages publiés par game-service (Producer). */
@Service
public class GameConsumer {

    private final ExternalEventService externalEventService;

    public GameConsumer(ExternalEventService externalEventService) {
        this.externalEventService = externalEventService;
    }

    @RabbitListener(queues = RabbitMQConfig.GAME_PLAYED_QUEUE)
    public void recevoirPartieJouee(String message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE NOTIFICATION : PARTIE JOUÉE");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
        externalEventService.partieJouee(message);
    }
}
