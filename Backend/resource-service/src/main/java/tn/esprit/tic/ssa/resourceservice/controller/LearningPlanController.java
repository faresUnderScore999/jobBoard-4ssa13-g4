
package tn.esprit.tic.ssa.resourceservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.dto.LearningPlanDto;
import tn.esprit.tic.ssa.resourceservice.service.LearningPlanService;

@RestController
@RequestMapping("/api/resources/learning-plan")
@RequiredArgsConstructor
@Tag(
        name = "Learning Plan",
        description = "Plans d'apprentissage personnalises"
)
public class LearningPlanController {

    private final LearningPlanService learningPlanService;

    @GetMapping("/{childId}")
    @Operation(
            summary = "Generer un plan d'apprentissage personnalise"
    )
    public LearningPlanDto generatePlan(
            @PathVariable("childId") Long childId,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Token JWT obligatoire");
        }

        return learningPlanService.generatePlan(
                childId,
                authorization
        );
    }
}
