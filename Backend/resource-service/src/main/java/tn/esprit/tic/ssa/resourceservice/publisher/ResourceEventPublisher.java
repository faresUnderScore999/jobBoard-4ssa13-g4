
package tn.esprit.tic.ssa.resourceservice.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
                event,
                bearerHeader()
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
                event,
                bearerHeader()
        );

        log.info(
                "Resource created event sent: {}",
                event.resourceId()
        );
    }

    // Propagation du jeton Keycloak dans l'appel asynchrone (en-tete du message)
    private static MessagePostProcessor bearerHeader() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return message -> {
            if (auth instanceof JwtAuthenticationToken jwt) {
                message.getMessageProperties().setHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + jwt.getToken().getTokenValue());
            }
            return message;
        };
    }
}
