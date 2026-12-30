package com.example.consultation_service.messaging;

import com.example.consultation_service.config.RabbitConfig;
import com.example.consultation_service.config.TokenRelay;
import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.FollowUpNote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Producteur RabbitMQ : publie les 3 événements asynchrones de consultation-service
@Component
public class ConsultationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ConsultationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ConsultationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // A1 : rendez-vous confirmé -> exchange fanout (communication-service + schedule-service)
    public void publishConfirmed(Appointment a) {
        String message = "EVENT=ConsultationConfirmed"
                + "; appointmentId=" + a.getId()
                + "; parentId=" + a.getParentId()
                + "; childId=" + a.getChildId()
                + "; specialist=" + specialistName(a)
                + "; mode=" + a.getMode()
                + "; startAt=" + a.getStartAt();
        send(RabbitConfig.CONFIRMED_EXCHANGE, "", message);
    }

    // A2 : rendez-vous annulé -> exchange fanout (communication-service + schedule-service)
    public void publishCancelled(Appointment a, String cancelReason, boolean lateCancellation) {
        String message = "EVENT=ConsultationCancelled"
                + "; appointmentId=" + a.getId()
                + "; parentId=" + a.getParentId()
                + "; childId=" + a.getChildId()
                + "; specialist=" + specialistName(a)
                + "; startAt=" + a.getStartAt()
                + "; cancelReason=" + cancelReason
                + "; lateCancellation=" + lateCancellation
                + "; slotReleased=true";
        send(RabbitConfig.CANCELLED_EXCHANGE, "", message);
    }

    // A3 : note de suivi partagée -> une seule file (seul communication-service la lit)
    public void publishNoteShared(FollowUpNote note) {
        Appointment a = note.getAppointment();
        String content = note.getContent() == null ? "" : note.getContent();
        String preview = content.length() > 80 ? content.substring(0, 80) + "..." : content;

        String message = "EVENT=FollowUpNoteShared"
                + "; noteId=" + note.getId()
                + "; appointmentId=" + a.getId()
                + "; parentId=" + a.getParentId()
                + "; childId=" + a.getChildId()
                + "; authorId=" + note.getAuthorId()
                + "; preview=" + preview;
        send("", RabbitConfig.NOTE_SHARED_QUEUE, message);
    }

    // envoi asynchrone : si RabbitMQ est arrêté, le rendez-vous reste enregistré
    private void send(String exchange, String routingKey, String message) {
        try {
            String bearer = TokenRelay.currentBearer();
            rabbitTemplate.convertAndSend(exchange, routingKey, message, m -> {
                // propagation du jeton dans l'appel asynchrone (en-tête du message)
                if (bearer != null) {
                    m.getMessageProperties().setHeader("Authorization", bearer);
                }
                return m;
            });
            log.info("Message envoyé (exchange='{}', clé='{}') : {}", exchange, routingKey, message);
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponible, message non envoyé (exchange='{}', clé='{}') : {}",
                    exchange, routingKey, message);
        }
    }

    private String specialistName(Appointment a) {
        return a.getSpecialist() == null ? "inconnu"
                : a.getSpecialist().getFirstName() + " " + a.getSpecialist().getLastName();
    }
}