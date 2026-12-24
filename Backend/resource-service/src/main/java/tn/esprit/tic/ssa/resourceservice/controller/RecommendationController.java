package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.dto.RecommendationDto;
import tn.esprit.tic.ssa.resourceservice.service.RecommendationService;

import java.util.List;

@RestController
@RequestMapping("/api/resources/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/me")
    public ResponseEntity<List<RecommendationDto>> recommend(
            @RequestParam(required = false) Integer age) {

        return ResponseEntity.ok(
                recommendationService.recommend(age));
    }
}