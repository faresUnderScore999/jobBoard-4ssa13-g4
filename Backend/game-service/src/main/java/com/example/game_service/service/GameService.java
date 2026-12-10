package com.example.game_service.service;

import com.example.game_service.model.Game;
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

    public GameService(GameRepository gameRepository,
                       LevelRepository levelRepository,
                       SessionRepository sessionRepository) {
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

    public Game update(Long id, Game game) {
        findById(id);
        game.setId(id);
        return gameRepository.save(game);
    }

    public void delete(Long id) {
        findById(id);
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
