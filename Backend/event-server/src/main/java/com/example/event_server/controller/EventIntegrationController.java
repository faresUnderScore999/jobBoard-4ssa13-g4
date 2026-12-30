package com.example.event_server.controller;

import com.example.event_server.dto.EventDto;
import com.example.event_server.service.EventIntegrationService;
import com.example.event_server.service.EventIntegrationService.LinkedCourses;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/events")
public class EventIntegrationController {
    private final EventIntegrationService service;

    public EventIntegrationController(EventIntegrationService service) {
        this.service = service;
    }

    @GetMapping("/recommendations/{childId}")
    public List<EventDto> recommend(@PathVariable String childId) {
        return service.recommend(childId);
    }

    @GetMapping("/events/{eventId}/follow-up")
    public EventIntegrationService.FollowUp followUp(@PathVariable Long eventId, @AuthenticationPrincipal Jwt jwt) {
        return service.followUp(eventId, "Bearer " + jwt.getTokenValue());
    }

    @GetMapping("/events/{eventId}/activity-pack")
    public EventIntegrationService.ActivityPack activityPack(@PathVariable Long eventId) {
        return service.activityPack(eventId);
    }

    public record CourseLink(Long courseId) {}

    @PostMapping("/events/{eventId}/courses")
    public LinkedCourses link(@PathVariable Long eventId, @RequestBody CourseLink request) {
        if (request.courseId() == null || request.courseId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive courseId is required");
        }
        return service.link(eventId, request.courseId());
    }
}
