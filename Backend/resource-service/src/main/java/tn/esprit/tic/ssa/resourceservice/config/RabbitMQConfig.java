
package tn.esprit.tic.ssa.resourceservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

@Configuration
public class RabbitMQConfig {

    // ==============================
    // Consultation des ressources
    // ==============================

    public static final String EXCHANGE =
            "resource.exchange";

    public static final String CONSULTATION_QUEUE =
            "resource.consultation.queue";

    public static final String CONSULTATION_ROUTING_KEY =
            "resource.consulted";

    @Bean
    public TopicExchange resourceExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue resourceConsultationQueue() {
        return QueueBuilder
                .durable(CONSULTATION_QUEUE)
                .build();
    }

    @Bean
    public Binding resourceConsultationBinding() {
        return BindingBuilder
                .bind(resourceConsultationQueue())
                .to(resourceExchange())
                .with(CONSULTATION_ROUTING_KEY);
    }

    // ==============================
    // Evaluation des utilisateurs
    // ==============================

    public static final String EVALUATION_EXCHANGE =
            "evaluation.exchange";

    public static final String EVALUATION_QUEUE =
            "resource.evaluation.queue";

    public static final String EVALUATION_ROUTING_KEY =
            "evaluation.completed";

    @Bean
    public TopicExchange evaluationExchange() {
        return new TopicExchange(EVALUATION_EXCHANGE);
    }

    @Bean
    public Queue resourceEvaluationQueue() {
        return QueueBuilder
                .durable(EVALUATION_QUEUE)
                .build();
    }

    @Bean
    public Binding resourceEvaluationBinding() {
        return BindingBuilder
                .bind(resourceEvaluationQueue())
                .to(evaluationExchange())
                .with(EVALUATION_ROUTING_KEY);
    }

    // ==============================
    // F7 : Creation des ressources
    // ==============================

    public static final String RESOURCE_CREATED_ROUTING_KEY =
            "resource.created";

    public static final String RESOURCE_CREATED_TEST_QUEUE =
            "resource.created.test.queue";

    @Bean
    public Queue resourceCreatedTestQueue() {
        return QueueBuilder
                .durable(RESOURCE_CREATED_TEST_QUEUE)
                .build();
    }

    @Bean
    public Binding resourceCreatedBinding() {
        return BindingBuilder
                .bind(resourceCreatedTestQueue())
                .to(resourceExchange())
                .with(RESOURCE_CREATED_ROUTING_KEY);
    }

    // ==============================
    // Convertisseur JSON
    // ==============================

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
