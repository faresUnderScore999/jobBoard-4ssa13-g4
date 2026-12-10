
package tn.esprit.tic.ssa.resourceservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tic.ssa.resourceservice.dto.RecommendationDto;
import tn.esprit.tic.ssa.resourceservice.service.RecommendationService;

import java.util.List;

@RestController
@RequestMapping("/api/resources/recommendations")
@RequiredArgsConstructor
@Tag(
        name = "Recommendations",
        description = "Recommandations personnalisees de ressources"
)
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/me")
    @Operation(
            summary = "Recommandations personnalisees",
            description = "Recommande des ressources selon le profil, "
                    + "le role, l'age et l'historique de consultation"
    )
    public ResponseEntity<List<RecommendationDto>> recommend(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization,

            @RequestParam(
                    required = false
            ) Integer age) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Token JWT obligatoire");
        }

        return ResponseEntity.ok(
                recommendationService.recommend(
                        authorization, age)
        );
    }
}
