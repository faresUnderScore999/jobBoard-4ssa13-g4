package com.example.cours_service.controller;

import com.example.cours_service.dto.CompetenceRequest;
import com.example.cours_service.dto.CompetenceResponse;
import com.example.cours_service.service.CompetenceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/cours/competences")
public class CompetenceController {

    private final CompetenceService competenceService;

    public CompetenceController(CompetenceService competenceService) {
        this.competenceService = competenceService;
    }

    @GetMapping
    public ResponseEntity<List<CompetenceResponse>> findAll() {
        return ResponseEntity.ok(competenceService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompetenceResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(competenceService.findById(id));
    }

    @GetMapping("/by-child")
    public ResponseEntity<List<CompetenceResponse>> findByChildId(@RequestParam Long childId) {
        return ResponseEntity.ok(competenceService.findByChildId(childId));
    }

    @PostMapping
    public ResponseEntity<CompetenceResponse> create(@Valid @RequestBody CompetenceRequest request) {
        CompetenceResponse created = competenceService.create(request);
        return ResponseEntity.created(URI.create("/cours/competences/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompetenceResponse> update(@PathVariable Long id, @Valid @RequestBody CompetenceRequest request) {
        return ResponseEntity.ok(competenceService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        competenceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
