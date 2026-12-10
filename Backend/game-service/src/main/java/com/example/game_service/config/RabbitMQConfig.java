package com.example.game_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EVENT_QUEUE = "eventQueue";
    public static final String GAME_ACTIVATION_QUEUE = "game-activation-queue";
    public static final String GAME_PLAYED_QUEUE = "game.played";

    @Bean
    public Queue eventQueue() {
        return new Queue(EVENT_QUEUE, true);
    }

    @Bean
    public Queue gameActivationQueue() {
        return new Queue(GAME_ACTIVATION_QUEUE, true);
    }

    @Bean
    public Queue gamePlayedQueue() {
        return new Queue(GAME_PLAYED_QUEUE, true);
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }
}