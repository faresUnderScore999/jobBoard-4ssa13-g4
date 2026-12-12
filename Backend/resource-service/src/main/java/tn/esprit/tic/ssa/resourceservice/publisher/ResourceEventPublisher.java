
package tn.esprit.tic.ssa.resourceservice.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import tn.esprit.tic.ssa.resourceservice.config.RabbitMQConfig;
import tn.esprit.tic.ssa.resourceservice.event.ResourceConsultedEvent;
import tn.esprit.tic.ssa.resourceservice.event.ResourceCreatedEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    // Publication de la consultation
    public void publishConsultation(
            ResourceConsultedEvent event) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CONSULTATION_ROUTING_KEY,
                event
        );

        log.info(
                "Consultation event sent: {}",
                event.getEventId()
        );
    }

    // F7 : Publication de la creation
    public void publishResourceCreated(
            ResourceCreatedEvent event) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.RESOURCE_CREATED_ROUTING_KEY,
                event
        );

        log.info(
                "Resource created event sent: {}",
                event.resourceId()
        );
    }
}
