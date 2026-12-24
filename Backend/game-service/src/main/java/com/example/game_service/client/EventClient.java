package com.example.game_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDateTime;
import java.util.List;

@FeignClient(name = "event-server")
public interface EventClient {
    record Event(Long id, String title, LocalDateTime startAt, String location,
                 int capacity, Long eventTypeId, List<Long> linkedGameIds) {}
    record LinkStatus(Long gameId, Boolean linked) {}

    @GetMapping("/events/events/by-game/{gameId}")
    List<Event> findEvents(@PathVariable("gameId") Long gameId);

    @GetMapping("/events/events/by-game/{gameId}/exists")
    LinkStatus checkLinks(@PathVariable("gameId") Long gameId);
}
