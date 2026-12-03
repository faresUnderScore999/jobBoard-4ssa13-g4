package com.example.cours_service.controller;

import com.example.cours_service.dto.EvaluationRequest;
import com.example.cours_service.dto.EvaluationResponse;
import com.example.cours_service.service.EvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/cours/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping
    public ResponseEntity<List<EvaluationResponse>> findAll() {
        return ResponseEntity.ok(evaluationService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EvaluationResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(evaluationService.findById(id));
    }

    @GetMapping("/by-course")
    public ResponseEntity<List<EvaluationResponse>> findByCourseId(@RequestParam Long courseId) {
        return ResponseEntity.ok(evaluationService.findByCourseId(courseId));
    }

    @PostMapping
    public ResponseEntity<EvaluationResponse> create(@Valid @RequestBody EvaluationRequest request) {
        EvaluationResponse created = evaluationService.create(request);
        return ResponseEntity.created(URI.create("/cours/evaluations/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EvaluationResponse> update(@PathVariable Long id, @Valid @RequestBody EvaluationRequest request) {
        return ResponseEntity.ok(evaluationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        evaluationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
