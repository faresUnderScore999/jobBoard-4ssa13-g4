package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.model.EvaluationRecommendation;
import tn.esprit.tic.ssa.resourceservice.repository.EvaluationRecommendationRepository;
import tn.esprit.tic.ssa.resourceservice.service.KeycloakUserService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/evaluation-recommendations")
public class EvaluationRecommendationController {

    private final EvaluationRecommendationRepository repository;
    private final KeycloakUserService keycloakUserService;

    @GetMapping("/{childId}")
    public List<EvaluationRecommendation> getByChild(
            @PathVariable("childId") Long childId) {

        var user = keycloakUserService.getCurrentUser();

        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces reserve aux administrateurs");
        }

        if (childId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identifiant enfant invalide");
        }

        return repository
                .findByChildIdOrderByCreatedAtDesc(childId);
    }
}