package com.example.event_server.producer;

import com.example.event_server.config.RabbitMQConfig;
import com.example.event_server.entity.ScheduleChange;
import com.example.event_server.repository.ScheduleChangeRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SchedulePublisher {
    private final ScheduleChangeRepository changes;
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper = new ObjectMapper();

    public SchedulePublisher(ScheduleChangeRepository changes, RabbitTemplate rabbit) {
        this.changes = changes;
        this.rabbit = rabbit;
    }

    // Only committed rows are visible. A failed publish leaves the row for the next poll.
    @Scheduled(fixedDelayString = "${schedule.publish-delay-ms:2000}")
    public void publish() throws Exception {
        for (ScheduleChange change : changes.findTop100ByOrderByIdAsc()) {
            String json = mapper.writeValueAsString(change.message());
            rabbit.invoke(channel -> {
                channel.convertAndSend(RabbitMQConfig.REGISTRATION_QUEUE, json);
                channel.waitForConfirmsOrDie(5000);
                return null;
            });
            changes.delete(change);
        }
    }
}
