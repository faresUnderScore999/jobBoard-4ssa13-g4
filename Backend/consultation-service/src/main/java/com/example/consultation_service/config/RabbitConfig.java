package com.example.consultation_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Connexion RabbitMQ + exchanges, files et liaisons de consultation-service (producteur)
@Configuration
public class RabbitConfig {

    // Files lues par communication-service (noms inchangés)
    public static final String CONFIRMED_QUEUE = "consultation.confirmed";      // A1
    public static final String CANCELLED_QUEUE = "consultation.cancelled";      // A2
    public static final String NOTE_SHARED_QUEUE = "consultation.note-shared";  // A3

    // Files propres à schedule-service : chaque consommateur a sa file
    public static final String SCHEDULE_CONFIRMED_QUEUE = "schedule.consultation.confirmed";
    public static final String SCHEDULE_CANCELLED_QUEUE = "schedule.consultation.cancelled";

    // Exchanges fanout : une copie du message pour chaque file liée
    public static final String CONFIRMED_EXCHANGE = "consultation.confirmed.fanout";
    public static final String CANCELLED_EXCHANGE = "consultation.cancelled.fanout";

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

    // crée automatiquement les exchanges, files et liaisons ci-dessous dans RabbitMQ
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    // ---------- Files ----------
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

    @Bean
    public Queue scheduleConfirmedQueue() {
        return new Queue(SCHEDULE_CONFIRMED_QUEUE, true);
    }

    @Bean
    public Queue scheduleCancelledQueue() {
        return new Queue(SCHEDULE_CANCELLED_QUEUE, true);
    }

    // ---------- Exchanges ----------
    @Bean
    public FanoutExchange confirmedExchange() {
        return new FanoutExchange(CONFIRMED_EXCHANGE, true, false);
    }

    @Bean
    public FanoutExchange cancelledExchange() {
        return new FanoutExchange(CANCELLED_EXCHANGE, true, false);
    }

    // ---------- Liaisons : A1 et A2 arrivent dans les 2 files ----------
    @Bean
    public Binding confirmedToCommunication() {
        return BindingBuilder.bind(confirmedQueue()).to(confirmedExchange());
    }

    @Bean
    public Binding confirmedToSchedule() {
        return BindingBuilder.bind(scheduleConfirmedQueue()).to(confirmedExchange());
    }

    @Bean
    public Binding cancelledToCommunication() {
        return BindingBuilder.bind(cancelledQueue()).to(cancelledExchange());
    }

    @Bean
    public Binding cancelledToSchedule() {
        return BindingBuilder.bind(scheduleCancelledQueue()).to(cancelledExchange());
    }
}