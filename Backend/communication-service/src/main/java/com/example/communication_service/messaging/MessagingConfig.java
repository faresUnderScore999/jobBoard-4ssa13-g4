package com.example.communication_service.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologie RabbitMQ du communication-service : un exchange "topic" et une file par traitement asynchrone.
 * La connexion (spring.rabbitmq.*) est configurée par Spring Boot.
 */
@Configuration
public class MessagingConfig {

    public static final String EXCHANGE = "communication.exchange";

    public static final String RK_REQUEST_URGENT = "communication.request.urgent";
    public static final String RK_REQUEST_SENT = "communication.request.sent";
    public static final String RK_BOARD_ADAPTED = "communication.board.adapted";

    public static final String Q_URGENT_ALERTS = "communication.urgent-alerts";
    public static final String Q_REQUEST_ANALYTICS = "communication.request-analytics";
    public static final String Q_BOARD_NOTIFICATIONS = "communication.board-notifications";

    @Bean
    TopicExchange communicationExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue urgentAlertsQueue() {
        return QueueBuilder.durable(Q_URGENT_ALERTS).build();
    }

    @Bean
    Queue requestAnalyticsQueue() {
        return QueueBuilder.durable(Q_REQUEST_ANALYTICS).build();
    }

    @Bean
    Queue boardNotificationsQueue() {
        return QueueBuilder.durable(Q_BOARD_NOTIFICATIONS).build();
    }

    @Bean
    Binding urgentAlertsBinding() {
        return BindingBuilder.bind(urgentAlertsQueue()).to(communicationExchange()).with(RK_REQUEST_URGENT);
    }

    @Bean
    Binding requestAnalyticsBinding() {
        return BindingBuilder.bind(requestAnalyticsQueue()).to(communicationExchange()).with(RK_REQUEST_SENT);
    }

    @Bean
    Binding boardNotificationsBinding() {
        return BindingBuilder.bind(boardNotificationsQueue()).to(communicationExchange()).with(RK_BOARD_ADAPTED);
    }

    /** Messages en JSON (utilisé à la fois par RabbitTemplate et par les @RabbitListener). */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
