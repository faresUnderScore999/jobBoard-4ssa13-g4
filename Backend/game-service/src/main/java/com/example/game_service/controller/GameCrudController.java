package com.example.game_service.controller;

import com.example.game_service.model.Game;
import com.example.game_service.model.Level;
import com.example.game_service.model.Session;
import com.example.game_service.service.GameService;
import com.example.game_service.service.LevelService;
import com.example.game_service.service.SessionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/games")
public class GameCrudController {

    private final GameService gameService;
    private final LevelService levelService;
    private final SessionService sessionService;

    public GameCrudController(GameService gameService,
                              LevelService levelService,
                              SessionService sessionService) {
        this.gameService = gameService;
        this.levelService = levelService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public List<Game> list() {
        return gameService.findAll();
    }

    @GetMapping("/{id}")
    public Game get(@PathVariable Long id) {
        return gameService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Game create(@RequestBody Game game) {
        return gameService.create(game);
    }

    @PutMapping("/{id}")
    public Game update(@PathVariable Long id, @RequestBody Game game) {
        return gameService.update(id, game);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        gameService.delete(id);
    }

    @GetMapping("/{gameId}/levels")
    public List<Level> listLevels(@PathVariable Long gameId) {
        return levelService.findByGameId(gameId);
    }

    @GetMapping("/{gameId}/sessions")
    public List<Session> listSessions(@PathVariable Long gameId) {
        return sessionService.findByGameId(gameId);
    }
}
