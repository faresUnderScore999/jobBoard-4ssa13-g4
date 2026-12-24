package com.example.communication_service.messaging;

import com.example.communication_service.messaging.CommunicationEvents.BoardAdaptedEvent;
import com.example.communication_service.messaging.CommunicationEvents.RequestSentEvent;
import com.example.communication_service.messaging.CommunicationEvents.RequestUrgentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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
        publish(MessagingConfig.RK_REQUEST_URGENT, event);
    }

    public void requestSent(RequestSentEvent event) {
        publish(MessagingConfig.RK_REQUEST_SENT, event);
    }

    public void boardAdapted(BoardAdaptedEvent event) {
        publish(MessagingConfig.RK_BOARD_ADAPTED, event);
    }

    private void publish(String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(MessagingConfig.EXCHANGE, routingKey, event);
            log.info("[RabbitMQ] {} publié : {}", routingKey, event);
        } catch (AmqpException e) {
            log.warn("[RabbitMQ] échec de publication {} (broker indisponible ?) : {}", routingKey, e.getMessage());
        }
    }
}
