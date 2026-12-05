package com.example.consultation_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Connexion RabbitMQ + les 3 files utilisées par consultation-service (producteur)
@Configuration
public class RabbitConfig {

    public static final String CONFIRMED_QUEUE = "consultation.confirmed";      // A1
    public static final String CANCELLED_QUEUE = "consultation.cancelled";      // A2
    public static final String NOTE_SHARED_QUEUE = "consultation.note-shared";  // A3

    // connexion au serveur RabbitMQ (valeurs lues dans application.properties)
    @Bean
    public CachingConnectionFactory connectionFactory(
            @Value("${spring.rabbitmq.host}") String host,
            @Value("${spring.rabbitmq.port}") int port,
            @Value("${spring.rabbitmq.username}") String username,
            @Value("${spring.rabbitmq.password}") String password) {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    // outil pour envoyer les messages
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        return new RabbitTemplate(connectionFactory);
    }

    // crée automatiquement les files ci-dessous dans RabbitMQ
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    public Queue confirmedQueue() {
        return new Queue(CONFIRMED_QUEUE, true);   // true = la file survit au redémarrage
    }

    @Bean
    public Queue cancelledQueue() {
        return new Queue(CANCELLED_QUEUE, true);
    }

    @Bean
    public Queue noteSharedQueue() {
        return new Queue(NOTE_SHARED_QUEUE, true);
    }
}