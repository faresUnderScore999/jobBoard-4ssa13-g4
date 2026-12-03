package com.example.cours_service.controller;

import com.example.cours_service.dto.EvaluationResultRequest;
import com.example.cours_service.dto.EvaluationResultResponse;
import com.example.cours_service.service.EvaluationResultService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/cours/evaluation-results")
public class EvaluationResultController {

    private final EvaluationResultService evaluationResultService;

    public EvaluationResultController(EvaluationResultService evaluationResultService) {
        this.evaluationResultService = evaluationResultService;
    }

    @GetMapping
    public ResponseEntity<List<EvaluationResultResponse>> findAll() {
        return ResponseEntity.ok(evaluationResultService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EvaluationResultResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(evaluationResultService.findById(id));
    }

    @GetMapping("/by-evaluation")
    public ResponseEntity<List<EvaluationResultResponse>> findByEvaluationId(@RequestParam Long evaluationId) {
        return ResponseEntity.ok(evaluationResultService.findByEvaluationId(evaluationId));
    }

    @GetMapping("/by-child")
    public ResponseEntity<List<EvaluationResultResponse>> findByChildId(@RequestParam Long childId) {
        return ResponseEntity.ok(evaluationResultService.findByChildId(childId));
    }

    @PostMapping
    public ResponseEntity<EvaluationResultResponse> create(@Valid @RequestBody EvaluationResultRequest request) {
        EvaluationResultResponse created = evaluationResultService.create(request);
        return ResponseEntity.created(URI.create("/cours/evaluation-results/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EvaluationResultResponse> update(@PathVariable Long id, @Valid @RequestBody EvaluationResultRequest request) {
        return ResponseEntity.ok(evaluationResultService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        evaluationResultService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
