package com.example.game_service.service;

import com.example.game_service.client.EventClient;
import com.example.game_service.model.Game;
import com.example.game_service.model.GameDeactivation;
import com.example.game_service.repository.GameDeactivationRepository;
import feign.FeignException;
import com.example.game_service.repository.GameRepository;
import com.example.game_service.repository.LevelRepository;
import com.example.game_service.repository.SessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GameService {

    private final GameRepository gameRepository;
    private final LevelRepository levelRepository;
    private final SessionRepository sessionRepository;

    private final EventClient events;
    private final GameDeactivationRepository deactivations;

    public GameService(GameRepository gameRepository,
                       LevelRepository levelRepository,
                       SessionRepository sessionRepository,
                       EventClient events, GameDeactivationRepository deactivations) {
        this.events = events;
        this.deactivations = deactivations;
        this.gameRepository = gameRepository;
        this.levelRepository = levelRepository;
        this.sessionRepository = sessionRepository;
    }

    public List<Game> findAll() {
        return gameRepository.findAll();
    }

    public Game findById(Long id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Game introuvable : " + id));
    }

    public Game create(Game game) {
        game.setId(null);
        return gameRepository.save(game);
    }

    public record Update(String title, String category, Integer minLevel, Boolean active) {}

    @Transactional
    public Game update(Long id, Update update) {
        Game game = findById(id);
        if (update.title() != null) game.setTitle(update.title());
        if (update.category() != null) game.setCategory(update.category());
        if (update.minLevel() != null) game.setMinLevel(update.minLevel());
        if (update.active() != null) {
            if (game.isActive() && !update.active()) {
                deactivations.save(new GameDeactivation(id));
            }
            game.setActive(update.active());
        }
        return game;
    }

    public List<EventClient.Event> associatedEvents(Long id) {
        findById(id);
        try {
            var result = events.findEvents(id);
            if (result != null) return result;
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Missing event list");
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Event service unavailable", ex);
        }
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        EventClient.LinkStatus status;
        try {
            status = events.checkLinks(id);
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cannot verify event links", ex);
        }
        if (status == null || !id.equals(status.gameId()) || status.linked() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid event link response");
        }
        if (status.linked()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Game is linked to one or more events");
        }
        levelRepository.deleteByGameId(id);
        sessionRepository.deleteByGameId(id);
        gameRepository.deleteById(id);
    }

    @Transactional
    public List<Game> activateGames(List<Long> gameIds) {
        List<Game> games = gameRepository.findAllById(gameIds);
        if (games.size() != gameIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Some games were not found");
        }
        for (Game game : games) {
            if (!game.isActive()) {
                game.setActive(true);
            }
        }
        return gameRepository.saveAll(games);
    }
}
