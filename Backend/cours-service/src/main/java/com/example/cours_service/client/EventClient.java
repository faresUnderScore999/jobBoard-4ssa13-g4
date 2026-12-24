package com.example.cours_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDateTime;
import java.util.List;

// Appel synchrone de event-server par son nom Eureka
@FeignClient(name = "event-server")
public interface EventClient {

    record Event(Long id, String title, LocalDateTime startAt, String location, List<Long> linkedGameIds) {}

    @GetMapping("/events/events")
    List<Event> events();

    // événements futurs, non complets, où l'enfant n'est pas déjà inscrit
    @GetMapping("/events/recommendations/{childId}")
    List<Event> recommendations(@PathVariable("childId") String childId);
}
