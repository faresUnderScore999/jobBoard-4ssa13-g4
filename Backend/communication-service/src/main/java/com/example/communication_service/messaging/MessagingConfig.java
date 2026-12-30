package com.example.communication_service.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ du communication-service : connexion, producteur (RabbitTemplate),
 * consommateurs (@RabbitListener) et topologie (un exchange "topic" + une file par traitement asynchrone).
 * Spring Boot 4.2 ne configure pas RabbitMQ automatiquement ici : tout est déclaré explicitement.
 */
@Configuration
@EnableRabbit
public class MessagingConfig {

    public static final String EXCHANGE = "communication.exchange";

    public static final String RK_REQUEST_URGENT = "communication.request.urgent";
    public static final String RK_REQUEST_SENT = "communication.request.sent";
    public static final String RK_BOARD_ADAPTED = "communication.board.adapted";

    /** Exchange de resource-service : communication-service y publie, resource-service consomme. */
    public static final String RESOURCE_EXCHANGE = "resource.exchange";
    public static final String RK_RESOURCE_CONSULTED = "resource.consulted";

    public static final String Q_URGENT_ALERTS = "communication.urgent-alerts";
    public static final String Q_REQUEST_ANALYTICS = "communication.request-analytics";
    public static final String Q_BOARD_NOTIFICATIONS = "communication.board-notifications";

    public static final String JSON_LISTENER_FACTORY = "jsonListenerContainerFactory";

    // ----- Connexion (valeurs dans application.properties) -----

    @Bean
    ConnectionFactory rabbitConnectionFactory(@Value("${spring.rabbitmq.host}") String host,
                                              @Value("${spring.rabbitmq.port}") int port,
                                              @Value("${spring.rabbitmq.username}") String username,
                                              @Value("${spring.rabbitmq.password}") String password) {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    /** Messages en JSON, pour le producteur comme pour les consommateurs. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }

    /**
     * Consommateurs par défaut : messages texte (String), comme dans l'atelier RabbitMQ.
     * Utilisé par les consumers des autres microservices (package consumer).
     */
    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    /** Consommateurs des événements JSON internes à communication-service (package messaging). */
    @Bean
    SimpleRabbitListenerContainerFactory jsonListenerContainerFactory(ConnectionFactory connectionFactory,
                                                                      MessageConverter jsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        return factory;
    }

    /** Crée automatiquement l'exchange, les files et les liaisons ci-dessous dans RabbitMQ. */
    @Bean
    RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    // ----- Topologie -----

    @Bean
    TopicExchange communicationExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Même déclaration que dans resource-service : l'ordre de démarrage n'a pas d'importance. */
    @Bean
    TopicExchange resourceExchange() {
        return new TopicExchange(RESOURCE_EXCHANGE, true, false);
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
}
