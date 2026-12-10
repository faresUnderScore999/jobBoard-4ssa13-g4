package com.example.game_service.service;

import com.example.game_service.config.GamePlayedProducer;
import com.example.game_service.model.Session;
import com.example.game_service.repository.SessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SessionService {

    private final SessionRepository repository;
    private final GamePlayedProducer gamePlayedProducer;

    public SessionService(SessionRepository repository, GamePlayedProducer gamePlayedProducer) {
        this.repository = repository;
        this.gamePlayedProducer = gamePlayedProducer;
    }

    public List<Session> findAll() {
        return repository.findAll();
    }

    public List<Session> findByGameId(Long gameId) {
        return repository.findByGameId(gameId);
    }

    public Session findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session introuvable : " + id));
    }

    public Session create(Session session) {
        session.setId(null);
        Session saved = repository.save(session);
        gamePlayedProducer.publishGamePlayed(saved);
        return saved;
    }

    public Session update(Long id, Session session) {
        findById(id);
        session.setId(id);
        return repository.save(session);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
