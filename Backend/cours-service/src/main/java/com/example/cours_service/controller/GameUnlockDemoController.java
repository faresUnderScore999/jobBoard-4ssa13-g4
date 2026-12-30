package com.example.cours_service.controller;

import com.example.cours_service.domain.Competence;
import com.example.cours_service.service.CompetenceProgressService;
import com.example.cours_service.service.IdGenerator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class GameUnlockDemoController {
    private final IdGenerator ids;
    private final CompetenceProgressService progress;

    public GameUnlockDemoController(IdGenerator ids, CompetenceProgressService progress) {
        this.ids = ids;
        this.progress = progress;
    }

    public record Run(@NotNull UUID runId, @Positive long childId) {}

    // Isolate the level change from existing skills and normal catalog categories.
    @PostMapping("/cours/demo/game-unlock")
    public CompetenceProgressService.ProgressMessages unlock(@Valid @RequestBody Run run) {
        var skill = new Competence();
        skill.setId(ids.nextId("competences"));
        skill.setName("Demo-" + run.runId());
        skill.setChildId(run.childId());
        skill.setMastery(24);
        return progress.changeMastery(skill, 25);
    }
}
