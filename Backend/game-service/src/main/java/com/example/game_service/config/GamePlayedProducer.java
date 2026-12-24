package com.example.game_service.config;

import com.example.game_service.model.Session;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
        // propagation du jeton Keycloak dans l'appel asynchrone (en-tête du message)
        var auth = SecurityContextHolder.getContext().getAuthentication();
        rabbitTemplate.convertAndSend(RabbitMQConfig.GAME_PLAYED_QUEUE, (Object) message, m -> {
            if (auth instanceof JwtAuthenticationToken jwt) {
                m.getMessageProperties().setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getToken().getTokenValue());
            }
            return m;
        });
    }
}
