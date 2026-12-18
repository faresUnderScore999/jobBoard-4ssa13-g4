package com.example.game_service.service;

import com.example.game_service.config.GamePlayedProducer;
import com.example.game_service.model.Session;
import com.example.game_service.repository.SessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.game_service.repository.GameRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SessionService {

    private final SessionRepository repository;
    private final GamePlayedProducer gamePlayedProducer;

    private final GameRepository games;

    public SessionService(SessionRepository repository, GamePlayedProducer gamePlayedProducer, GameRepository games) {
        this.games = games;
        this.repository = repository;
        this.gamePlayedProducer = gamePlayedProducer;
    }

    public List<Session> mine(String owner, Long gameId) {
        return gameId == null ? repository.findByChildIdOrderByIdDesc(owner)
                : repository.findByChildIdAndGameIdOrderByIdDesc(owner, gameId);
    }

    public Session findMine(Long id, String owner) {
        return repository.findByIdAndChildId(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
    }

    public Session recordMine(String owner, Long gameId, Integer score) {
        if (gameId == null || gameId <= 0 || score == null || score < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a gameId and a non-negative score");
        }
        if (!games.existsById(gameId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found");
        }
        return create(new Session(null, owner, score, LocalDateTime.now(), gameId, null));
    }

    @Transactional
    public void deleteMine(Long id, String owner) {
        if (repository.deleteByIdAndChildId(id, owner) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        }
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
