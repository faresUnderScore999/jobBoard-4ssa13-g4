package com.example.event_server.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class EventProducer {

    public static final String EVENT_QUEUE = "eventQueue";

    private final RabbitTemplate rabbitTemplate;

    public EventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(EVENT_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}