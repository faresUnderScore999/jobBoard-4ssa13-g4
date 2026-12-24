package com.example.communication_service.messaging;

import com.example.communication_service.messaging.CommunicationEvents.RequestUrgentEvent;
import com.example.communication_service.model.Notification;
import com.example.communication_service.model.NotificationType;
import com.example.communication_service.model.RequestPriority;
import com.example.communication_service.model.RequestStatus;
import com.example.communication_service.repository.ChildRequestRepository;
import com.example.communication_service.repository.NotificationRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Asynchrone 1 : une demande urgente de l'enfant ("j'ai mal", "aide"...) déclenche une alerte pour les adultes.
 * Au-delà de 3 demandes urgentes non résolues en 1 heure, une alerte d'ESCALADE est ajoutée.
 */
@Component
public class UrgentAlertListener {

    static final int ESCALATION_THRESHOLD = 3;

    private static final Logger log = LoggerFactory.getLogger(UrgentAlertListener.class);

    private final NotificationRepository notifications;
    private final ChildRequestRepository requests;

    public UrgentAlertListener(NotificationRepository notifications, ChildRequestRepository requests) {
        this.notifications = notifications;
        this.requests = requests;
    }

    @RabbitListener(queues = MessagingConfig.Q_URGENT_ALERTS, containerFactory = MessagingConfig.JSON_LISTENER_FACTORY)
    public void onUrgentRequest(RequestUrgentEvent event) {
        log.info("[RabbitMQ] demande urgente reçue pour l'enfant {} : {}", event.childId(), event.sentence());
        notifications.save(Notification.of(event.childId(), NotificationType.DEMANDE_URGENTE,
                "Demande urgente : « " + event.sentence() + " »", event.requestId()));

        long openUrgent = requests.countByChildIdAndPriorityAndStatusNotAndSentAtAfter(event.childId(),
                RequestPriority.URGENT, RequestStatus.RESOLVED, LocalDateTime.now().minusHours(1));
        if (shouldEscalate(openUrgent)) {
            notifications.save(Notification.of(event.childId(), NotificationType.ESCALADE,
                    openUrgent + " demandes urgentes non résolues dans la dernière heure : intervention nécessaire",
                    event.requestId()));
            log.warn("[RabbitMQ] ESCALADE pour l'enfant {} ({} demandes urgentes ouvertes)", event.childId(), openUrgent);
        }
    }

    static boolean shouldEscalate(long openUrgentLastHour) {
        return openUrgentLastHour >= ESCALATION_THRESHOLD;
    }
}
