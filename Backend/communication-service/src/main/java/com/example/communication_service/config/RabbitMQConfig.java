package com.example.communication_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Files RabbitMQ consommées par communication-service (côté Consumer, comme Candidat dans l'atelier).
 * Les producteurs sont consultation-service et game-service : ils publient des messages texte
 * dans ces files via l'exchange par défaut.
 */
@Configuration
public class RabbitMQConfig {

    public static final String CONSULTATION_CONFIRMED_QUEUE = "consultation.confirmed";
    public static final String CONSULTATION_CANCELLED_QUEUE = "consultation.cancelled";
    public static final String CONSULTATION_NOTE_SHARED_QUEUE = "consultation.note-shared";
    public static final String GAME_PLAYED_QUEUE = "game.played";

    @Bean
    public Queue consultationConfirmedQueue() {
        return new Queue(CONSULTATION_CONFIRMED_QUEUE, true);
    }

    @Bean
    public Queue consultationCancelledQueue() {
        return new Queue(CONSULTATION_CANCELLED_QUEUE, true);
    }

    @Bean
    public Queue consultationNoteSharedQueue() {
        return new Queue(CONSULTATION_NOTE_SHARED_QUEUE, true);
    }

    @Bean
    public Queue gamePlayedQueue() {
        return new Queue(GAME_PLAYED_QUEUE, true);
    }
}
