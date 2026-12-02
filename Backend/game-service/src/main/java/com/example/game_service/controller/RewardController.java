package com.example.game_service.controller;

import com.example.game_service.model.Reward;
import com.example.game_service.service.RewardService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/rewards")
public class RewardController {

    private final RewardService service;

    public RewardController(RewardService service) {
        this.service = service;
    }

    @GetMapping
    public List<Reward> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Reward get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reward create(@RequestBody Reward reward) {
        return service.create(reward);
    }

    @PutMapping("/{id}")
    public Reward update(@PathVariable Long id, @RequestBody Reward reward) {
        return service.update(id, reward);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
