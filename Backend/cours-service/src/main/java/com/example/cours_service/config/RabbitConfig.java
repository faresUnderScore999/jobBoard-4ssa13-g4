package com.example.cours_service.config;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitConfig {

    public static final String EXCHANGE = "autismcare.events";

    // événements publiés par cours-service
    public static final String RK_EVAL_COMPLETED = "evaluation.completed";
    public static final String RK_LEVEL_CHANGED = "competence.level.changed";

    // événement reçu par cours-service
    public static final String RK_GAME_SESSION = "game.session.completed";

    // files (les files "demo" permettent de voir les messages dans l'interface)
    public static final String Q_GAME_SESSION = "course.game-session-completed";
    public static final String Q_EVAL_COMPLETED_DEMO = "course.evaluation-completed.demo";
    public static final String Q_LEVEL_CHANGED_DEMO = "course.competence-level-changed.demo";

    // ---------- connexion à RabbitMQ ----------

    @Bean
    public ConnectionFactory connectionFactory(
            @Value("${spring.rabbitmq.host:localhost}") String host,
            @Value("${spring.rabbitmq.port:5672}") int port,
            @Value("${spring.rabbitmq.username:guest}") String username,
            @Value("${spring.rabbitmq.password:guest}") String password) {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        return new RabbitTemplate(connectionFactory);
    }

    // crée automatiquement l'exchange et les files dans RabbitMQ au démarrage
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    // nécessaire pour que @RabbitListener fonctionne
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    // ---------- exchange, files et liaisons ----------

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue gameSessionQueue() {
        return QueueBuilder.durable(Q_GAME_SESSION).build();
    }

    @Bean
    public Queue evalCompletedDemoQueue() {
        return QueueBuilder.durable(Q_EVAL_COMPLETED_DEMO).build();
    }

    @Bean
    public Queue levelChangedDemoQueue() {
        return QueueBuilder.durable(Q_LEVEL_CHANGED_DEMO).build();
    }

    @Bean
    public Binding gameSessionBinding() {
        return BindingBuilder.bind(gameSessionQueue()).to(eventsExchange()).with(RK_GAME_SESSION);
    }

    @Bean
    public Binding evalCompletedDemoBinding() {
        return BindingBuilder.bind(evalCompletedDemoQueue()).to(eventsExchange()).with(RK_EVAL_COMPLETED);
    }

    @Bean
    public Binding levelChangedDemoBinding() {
        return BindingBuilder.bind(levelChangedDemoQueue()).to(eventsExchange()).with(RK_LEVEL_CHANGED);
    }
}