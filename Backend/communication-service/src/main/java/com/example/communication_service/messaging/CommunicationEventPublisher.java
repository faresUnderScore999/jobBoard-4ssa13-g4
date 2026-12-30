package com.example.communication_service.messaging;

import com.example.communication_service.config.TokenRelay;
import com.example.communication_service.messaging.CommunicationEvents.BoardAdaptedEvent;
import com.example.communication_service.messaging.CommunicationEvents.RequestSentEvent;
import com.example.communication_service.messaging.CommunicationEvents.RequestUrgentEvent;
import com.example.communication_service.messaging.CommunicationEvents.ResourceUsedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * Producteur : publie les événements métier. Si RabbitMQ est arrêté, l'action de l'utilisateur
 * n'échoue pas (la demande de l'enfant est déjà enregistrée) : l'erreur est seulement journalisée.
 */
@Component
public class CommunicationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CommunicationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public CommunicationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void requestUrgent(RequestUrgentEvent event) {
        publish(MessagingConfig.EXCHANGE, MessagingConfig.RK_REQUEST_URGENT, event);
    }

    public void requestSent(RequestSentEvent event) {
        publish(MessagingConfig.EXCHANGE, MessagingConfig.RK_REQUEST_SENT, event);
    }

    public void boardAdapted(BoardAdaptedEvent event) {
        publish(MessagingConfig.EXCHANGE, MessagingConfig.RK_BOARD_ADAPTED, event);
    }

    /** Vers un autre microservice : resource-service compte cette utilisation dans ses statistiques. */
    public void resourceUsed(ResourceUsedEvent event) {
        publish(MessagingConfig.RESOURCE_EXCHANGE, MessagingConfig.RK_RESOURCE_CONSULTED, event);
    }

    private void publish(String exchange, String routingKey, Object event) {
        try {
            // propagation du jeton Keycloak dans l'appel asynchrone (en-tête du message)
            String bearer = TokenRelay.currentBearer();
            rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
                if (bearer != null) {
                    message.getMessageProperties().setHeader(HttpHeaders.AUTHORIZATION, bearer);
                }
                return message;
            });
            log.info("[RabbitMQ] {} publié (jeton propagé : {}) : {}", routingKey, bearer != null, event);
        } catch (AmqpException e) {
            log.warn("[RabbitMQ] échec de publication {} (broker indisponible ?) : {}", routingKey, e.getMessage());
        }
    }
}
