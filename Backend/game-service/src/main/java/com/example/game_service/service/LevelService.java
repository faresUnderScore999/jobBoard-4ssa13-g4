package com.example.game_service.service;

import com.example.game_service.model.Level;
import com.example.game_service.repository.LevelRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LevelService {

    private final LevelRepository repository;

    public LevelService(LevelRepository repository) {
        this.repository = repository;
    }

    public List<Level> findAll() {
        return repository.findAll();
    }

    public List<Level> findByGameId(Long gameId) {
        return repository.findByGameId(gameId);
    }

    public Level findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Niveau introuvable : " + id));
    }

    public Level create(Level level) {
        level.setId(null);
        return repository.save(level);
    }

    public Level update(Long id, Level level) {
        findById(id);
        level.setId(id);
        return repository.save(level);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
