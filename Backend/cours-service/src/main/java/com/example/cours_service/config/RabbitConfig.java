package com.example.cours_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitConfig {

    // exchange de cours-service, ouvert aux autres services
    public static final String EXCHANGE = "autismcare.events";
    // exchange déjà écouté par resource-service
    public static final String EVALUATION_EXCHANGE = "evaluation.exchange";

    // publiés par cours-service
    public static final String RK_EVAL_COMPLETED = "evaluation.completed";
    public static final String RK_LEVEL_CHANGED = "competence.level.changed";
    public static final String RK_COURSE_ASSIGNED = "course.assigned";
    // reçu par cours-service
    public static final String RK_GAME_SESSION = "game.session.completed";

    // file de game-service : les jeux dont l'id arrive ici sont activés
    public static final String Q_GAME_ACTIVATION = "game-activation-queue";
    public static final String Q_GAME_SESSION = "course.game-session-completed";
    // files sans consommateur : les messages y restent visibles dans l'interface RabbitMQ
    public static final String Q_EVAL_COMPLETED_DEMO = "course.evaluation-completed.demo";
    public static final String Q_LEVEL_CHANGED_DEMO = "course.competence-level-changed.demo";
    public static final String Q_COURSE_ASSIGNED_DEMO = "course.course-assigned.demo";

    @Bean
    public ConnectionFactory connectionFactory(
            @Value("${spring.rabbitmq.host}") String host,
            @Value("${spring.rabbitmq.port}") int port,
            @Value("${spring.rabbitmq.username}") String username,
            @Value("${spring.rabbitmq.password}") String password) {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        return new RabbitTemplate(connectionFactory);
    }

    // crée les exchanges et les files dans RabbitMQ au démarrage
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange evaluationExchange() {
        return new TopicExchange(EVALUATION_EXCHANGE, true, false);
    }

    @Bean
    public Queue gameActivationQueue() {
        return new Queue(Q_GAME_ACTIVATION, true);
    }

    @Bean
    public Queue gameSessionQueue() {
        return new Queue(Q_GAME_SESSION, true);
    }

    @Bean
    public Queue evalCompletedDemoQueue() {
        return new Queue(Q_EVAL_COMPLETED_DEMO, true);
    }

    @Bean
    public Queue levelChangedDemoQueue() {
        return new Queue(Q_LEVEL_CHANGED_DEMO, true);
    }

    @Bean
    public Queue courseAssignedDemoQueue() {
        return new Queue(Q_COURSE_ASSIGNED_DEMO, true);
    }

    @Bean
    public Binding courseAssignedDemoBinding() {
        return BindingBuilder.bind(courseAssignedDemoQueue()).to(eventsExchange()).with(RK_COURSE_ASSIGNED);
    }

    @Bean
    public Binding gameSessionBinding() {
        return BindingBuilder.bind(gameSessionQueue()).to(eventsExchange()).with(RK_GAME_SESSION);
    }

    @Bean
    public Binding evalCompletedDemoBinding() {
        return BindingBuilder.bind(evalCompletedDemoQueue()).to(evaluationExchange()).with(RK_EVAL_COMPLETED);
    }

    @Bean
    public Binding levelChangedDemoBinding() {
        return BindingBuilder.bind(levelChangedDemoQueue()).to(eventsExchange()).with(RK_LEVEL_CHANGED);
    }
}
