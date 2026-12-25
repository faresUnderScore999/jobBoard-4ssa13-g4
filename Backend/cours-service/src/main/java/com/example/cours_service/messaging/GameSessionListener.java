package com.example.cours_service.messaging;

import com.example.cours_service.config.RabbitConfig;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.service.CompetenceProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

// A4 : game.session.completed -> cours-service. Une partie terminée fait évoluer la compétence de l'enfant
@Component
public class GameSessionListener {

    private static final Logger log = LoggerFactory.getLogger(GameSessionListener.class);

    public record GameSessionCompleted(Long sessionId, String childId, Long gameId, String category, Integer score) {}

    private final CompetenceRepository competences;
    private final CompetenceProgressService progress;
    private final JsonMapper mapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    public GameSessionListener(CompetenceRepository competences, CompetenceProgressService progress) {
        this.competences = competences;
        this.progress = progress;
    }

    @RabbitListener(queues = RabbitConfig.Q_GAME_SESSION)
    public void receive(Message message) {
        handle(new String(message.getBody(), StandardCharsets.UTF_8));
    }

    void handle(String json) {
        log.info("[cours] reçu game.session.completed : {}", json);
        GameSessionCompleted session;
        try {
            session = mapper.readValue(json, GameSessionCompleted.class);
        } catch (JacksonException e) {
            log.warn("[cours] message ignoré : JSON invalide");
            return;
        }
        if (session.childId() == null || session.score() == null || session.category() == null) {
            log.warn("[cours] message ignoré : childId, score ou category manquant");
            return;
        }
        // cours-service identifie un enfant par un nombre, Keycloak par un UUID
        if (!session.childId().matches("\\d{1,18}")) {
            log.warn("[cours] message ignoré : childId {} n'est pas un identifiant numérique", session.childId());
            return;
        }
        Competence competence = competences.findByChildId(Long.valueOf(session.childId())).stream()
                .filter(c -> session.category().equalsIgnoreCase(c.getName()))
                .findFirst().orElse(null);
        if (competence == null) {
            log.warn("[cours] aucune compétence '{}' pour l'enfant {}", session.category(), session.childId());
            return;
        }
        int delta = session.score() >= 70 ? 5 : (session.score() < 40 ? -3 : 1);
        progress.changeMastery(competence, competence.getMastery() + delta);
    }
}
