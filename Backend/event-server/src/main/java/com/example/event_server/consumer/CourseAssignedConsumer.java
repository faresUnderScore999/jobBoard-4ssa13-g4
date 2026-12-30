package com.example.event_server.consumer;

import com.example.event_server.dto.CourseAssignedMessage;
import com.example.event_server.service.CourseAssignmentEventService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CourseAssignedConsumer {
    private final CourseAssignmentEventService service;
    private final ObjectMapper mapper = new ObjectMapper()
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public CourseAssignedConsumer(CourseAssignmentEventService service) {
        this.service = service;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "event.course-assigned.queue", durable = "true"),
            exchange = @Exchange(value = "autismcare.events", type = "topic", durable = "true"),
            key = "course.assigned"))
    public void receive(String json) {
        // cours-service publishes JSON encoded as UTF-8 text/plain.
        CourseAssignedMessage message;
        try {
            message = mapper.readValue(json, CourseAssignedMessage.class);
        } catch (JsonProcessingException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid course.assigned JSON", ex);
        }
        if (message == null || !message.valid()) {
            throw new AmqpRejectAndDontRequeueException("Invalid course.assigned identifiers");
        }
        service.record(message);
    }
}
