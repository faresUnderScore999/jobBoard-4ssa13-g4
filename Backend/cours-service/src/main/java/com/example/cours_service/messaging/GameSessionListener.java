package com.example.cours_service.messaging;

import com.example.cours_service.config.RabbitConfig;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.repository.CompetenceRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GameSessionListener {

    private final CompetenceRepository competenceRepository;
    private final EventPublisher eventPublisher;

    public GameSessionListener(CompetenceRepository competenceRepository, EventPublisher eventPublisher) {
        this.competenceRepository = competenceRepository;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = RabbitConfig.Q_GAME_SESSION)
    public void onGameSessionCompleted(String message) {
        System.out.println("[course-eval] reçu game.session.completed : " + message);

        Long childId = longOf(message, "childId");
        Long score = longOf(message, "score");
        String category = stringOf(message, "category");

        if (childId == null || score == null || category == null) {
            System.out.println("[course-eval] message ignoré (childId, score ou category manquant)");
            return;
        }

        List<Competence> competences = competenceRepository.findByChildId(childId);
        Competence target = competences.stream()
                .filter(c -> c.getName() != null && c.getName().equalsIgnoreCase(category))
                .findFirst()
                .orElse(null);

        if (target == null) {
            System.out.println("[course-eval] aucune compétence '" + category + "' pour l'enfant " + childId);
            return;
        }

        int oldMastery = target.getMastery();
        int delta = score >= 70 ? 5 : (score < 40 ? -3 : 1);
        int newMastery = Math.max(0, Math.min(100, oldMastery + delta));
        target.setMastery(newMastery);
        competenceRepository.save(target);

        int oldLevel = Math.min(3, oldMastery / 25);
        int newLevel = Math.min(3, newMastery / 25);
        if (oldLevel != newLevel) {
            eventPublisher.publishCompetenceLevelChanged(
                    childId, target.getId(), target.getName(), oldLevel, newLevel);
        }
    }

    private static Long longOf(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
        return m.find() ? Long.valueOf(m.group(1)) : null;
    }

    private static String stringOf(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }
}