package com.example.game_service.service;

import com.example.game_service.model.Reward;
import com.example.game_service.repository.RewardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RewardService {

    private final RewardRepository repository;

    public RewardService(RewardRepository repository) {
        this.repository = repository;
    }

    public List<Reward> findAll() {
        return repository.findAll();
    }

    public Reward findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Récompense introuvable : " + id));
    }

    public Reward create(Reward reward) {
        reward.setId(null);
        return repository.save(reward);
    }

    public Reward update(Long id, Reward reward) {
        findById(id);
        reward.setId(id);
        return repository.save(reward);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
