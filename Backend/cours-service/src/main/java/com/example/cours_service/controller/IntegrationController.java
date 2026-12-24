package com.example.cours_service.controller;

import com.example.cours_service.service.IntegrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cours")
public class IntegrationController {

    private final IntegrationService service;

    public IntegrationController(IntegrationService service) {
        this.service = service;
    }

    // S1 : game-service
    @GetMapping("/children/{childId}/recommended-games")
    public IntegrationService.RecommendedGames recommendedGames(@PathVariable Long childId) {
        return service.recommendedGames(childId);
    }

    // S2 : event-server
    @GetMapping("/children/{childId}/recommended-events")
    public IntegrationService.EventsForLoad recommendedEvents(@PathVariable Long childId) {
        return service.eventsForLoad(childId);
    }

    // S3 : game-service + event-server
    @GetMapping("/courses/{courseId}/activity-pack")
    public IntegrationService.ActivityPack activityPack(@PathVariable Long courseId) {
        return service.activityPack(courseId);
    }

    // S4 : game-service + event-server
    @PostMapping("/course-assignments/{id}/validate")
    public IntegrationService.Validation validate(@PathVariable Long id) {
        return service.validate(id);
    }
}
