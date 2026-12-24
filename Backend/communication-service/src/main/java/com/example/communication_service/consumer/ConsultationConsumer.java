package com.example.communication_service.consumer;

import com.example.communication_service.config.RabbitMQConfig;
import com.example.communication_service.service.ExternalEventService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Consommateur des messages publiés par consultation-service (Producer). */
@Service
public class ConsultationConsumer {

    private final ExternalEventService externalEventService;

    public ConsultationConsumer(ExternalEventService externalEventService) {
        this.externalEventService = externalEventService;
    }

    @RabbitListener(queues = RabbitMQConfig.CONSULTATION_CONFIRMED_QUEUE)
    public void recevoirRendezVousConfirme(String message) {
        afficher("RENDEZ-VOUS CONFIRMÉ", message);
        externalEventService.rendezVousConfirme(message);
    }

    @RabbitListener(queues = RabbitMQConfig.CONSULTATION_CANCELLED_QUEUE)
    public void recevoirRendezVousAnnule(String message) {
        afficher("RENDEZ-VOUS ANNULÉ", message);
        externalEventService.rendezVousAnnule(message);
    }

    @RabbitListener(queues = RabbitMQConfig.CONSULTATION_NOTE_SHARED_QUEUE)
    public void recevoirNotePartagee(String message) {
        afficher("NOTE DE SUIVI PARTAGÉE", message);
        externalEventService.notePartagee(message);
    }

    private void afficher(String titre, String message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE NOTIFICATION : " + titre);
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
