package tn.esprit.tic.ssa.resourceservice.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.esprit.tic.ssa.resourceservice.config.RabbitMQConfig;
import tn.esprit.tic.ssa.resourceservice.event.ResourceConsultedEvent;
import tn.esprit.tic.ssa.resourceservice.model.ProcessedConsultation;
import tn.esprit.tic.ssa.resourceservice.repository.ProcessedConsultationRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceEventConsumer {

    private final ProcessedConsultationRepository repository;

    @RabbitListener(
            queues = RabbitMQConfig.CONSULTATION_QUEUE)
    public void consumeConsultation(
            ResourceConsultedEvent event) {

        ProcessedConsultation consultation =
                new ProcessedConsultation(
                        event.getConsultationId(),
                        event.getResourceId(),
                        event.getDuration(),
                        event.getDateConsultation()
                );

        repository.save(consultation);

        log.info(
                "Consultation processed: {}",
                event.getConsultationId()
        );
    }
}