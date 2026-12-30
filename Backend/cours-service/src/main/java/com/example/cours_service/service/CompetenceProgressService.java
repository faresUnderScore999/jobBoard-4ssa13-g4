package com.example.cours_service.service;

import com.example.cours_service.client.GameClient;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.messaging.EventPublisher;
import com.example.cours_service.repository.CompetenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

// Règle unique de progression, utilisée par les évaluations et par les parties de jeu
@Service
public class CompetenceProgressService {

    private static final Logger log = LoggerFactory.getLogger(CompetenceProgressService.class);

    private final CompetenceRepository competences;
    private final EventPublisher publisher;
    private final GameClient games;

    public CompetenceProgressService(CompetenceRepository competences, EventPublisher publisher, GameClient games) {
        this.competences = competences;
        this.publisher = publisher;
        this.games = games;
    }

    // paliers : 0 (0-24), 1 (25-49), 2 (50-74), 3 (75-100)
    public static int level(int mastery) {
        return Math.min(3, mastery / 25);
    }

    public record ProgressMessages(EventPublisher.Publication level, EventPublisher.Publication activation) {}

    public ProgressMessages changeMastery(Competence competence, int mastery) {
        int oldLevel = level(competence.getMastery());
        competence.setMastery(Math.max(0, Math.min(100, mastery)));
        competences.save(competence);
        int newLevel = level(competence.getMastery());
        if (newLevel == oldLevel) return new ProgressMessages(null, null);

        var levelMessage = publisher.publishLevelChanged(competence, oldLevel, newLevel);
        return new ProgressMessages(levelMessage, newLevel > oldLevel ? unlockGames(competence, newLevel) : null);
    }

    // palier supérieur : les jeux inactifs de cette catégorie deviennent accessibles
    private EventPublisher.Publication unlockGames(Competence competence, int level) {
        try {
            List<Long> ids = games.games().stream()
                    .filter(g -> !g.active() && g.minLevel() <= level)
                    .filter(g -> g.category() != null && g.category().equalsIgnoreCase(competence.getName()))
                    .map(GameClient.Game::id)
                    .toList();
            if (!ids.isEmpty()) return publisher.publishGameActivation(ids);
        } catch (RuntimeException e) {
            // la progression est déjà enregistrée : elle ne doit pas échouer si game-service est arrêté
            log.warn("[cours] jeux non débloqués, game-service indisponible : {}", e.getMessage());
        }
        return null;
    }
}
