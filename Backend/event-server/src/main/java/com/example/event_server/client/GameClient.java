package com.example.event_server.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "game-service")
public interface GameClient {
    @GetMapping("/games/games/{id}")
    Game findById(@PathVariable("id") Long id);

    record Game(Long id, String title, Boolean active) {}
}
