package com.example.game_service.consumer;

import com.example.game_service.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class EventConsumer {

    @RabbitListener(queues = RabbitMQConfig.EVENT_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION  ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}