package com.example.game_service.controller;

import com.example.game_service.model.Level;
import com.example.game_service.service.LevelService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/levels")
public class LevelController {

    private final LevelService service;

    public LevelController(LevelService service) {
        this.service = service;
    }

    @GetMapping
    public List<Level> list(@RequestParam(required = false) Long gameId) {
        if (gameId != null) {
            return service.findByGameId(gameId);
        }
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Level get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Level create(@RequestBody Level level) {
        return service.create(level);
    }

    @PutMapping("/{id}")
    public Level update(@PathVariable Long id, @RequestBody Level level) {
        return service.update(id, level);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
