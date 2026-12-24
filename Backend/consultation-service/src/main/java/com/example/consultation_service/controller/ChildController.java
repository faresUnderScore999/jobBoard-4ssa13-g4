package com.example.consultation_service.controller;

import com.example.consultation_service.dto.ActivityReportResponse;
import com.example.consultation_service.dto.DossierResponse;
import com.example.consultation_service.dto.RecommendationResponse;
import com.example.consultation_service.service.ActivityService;
import com.example.consultation_service.service.DossierService;
import com.example.consultation_service.service.RecommendationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/consultations/children")
public class ChildController {

    private final ActivityService activityService;
    private final DossierService dossierService;
    private final RecommendationService recommendationService;

    public ChildController(ActivityService activityService, DossierService dossierService,
                           RecommendationService recommendationService) {
        this.activityService = activityService;
        this.dossierService = dossierService;
        this.recommendationService = recommendationService;
    }

    // S2 - bilan des jeux (game-service)
    @GetMapping("/{childId}/activity-report")
    public ActivityReportResponse activityReport(@PathVariable String childId) {
        return activityService.report(childId);
    }

    // S3 - dossier complet (cours-service + game-service)
    @GetMapping("/{childId}/dossier")
    public DossierResponse dossier(@PathVariable String childId) {
        return dossierService.dossier(childId);
    }

    // S4 - recommandation de spécialiste (cours-service + game-service)
    @GetMapping("/{childId}/recommendation")
    public RecommendationResponse recommendation(@PathVariable String childId) {
        return recommendationService.recommend(childId);
    }
}