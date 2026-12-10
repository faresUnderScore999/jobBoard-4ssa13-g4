package com.example.game_service.config;

import com.example.game_service.model.Session;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Producteur RabbitMQ : publie un événement game.played pour chaque session de jeu enregistrée
@Component
public class GamePlayedProducer {

    private final RabbitTemplate rabbitTemplate;

    public GamePlayedProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishGamePlayed(Session session) {
        String message = "EVENT=GamePlayed"
                + "; sessionId=" + session.getId()
                + "; childId=" + session.getChildId()
                + "; gameId=" + session.getGameId()
                + "; score=" + session.getScore()
                + "; playedAt=" + session.getPlayedAt();
        rabbitTemplate.convertAndSend(RabbitMQConfig.GAME_PLAYED_QUEUE, message);
    }
}
