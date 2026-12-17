package com.example.game_service.producer;

import com.example.game_service.config.RabbitMQConfig;
import com.example.game_service.repository.GameDeactivationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GameDeactivationPublisher {
    private final GameDeactivationRepository outbox;
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper = new ObjectMapper();

    public GameDeactivationPublisher(GameDeactivationRepository outbox, RabbitTemplate rabbit) {
        this.outbox = outbox;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${game.deactivation.publish-delay-ms:2000}")
    public void publish() throws JsonProcessingException {
        for (var change : outbox.findTop100ByOrderByIdAsc()) {
            String json = mapper.writeValueAsString(Map.of("gameId", change.getGameId()));
            rabbit.invoke(channel -> {
                channel.convertAndSend(RabbitMQConfig.GAME_DEACTIVATED_QUEUE, json);
                channel.waitForConfirmsOrDie(5000);
                return null;
            });
            outbox.delete(change);
        }
    }
}
