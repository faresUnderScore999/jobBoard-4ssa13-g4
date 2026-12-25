package com.example.cours_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

// Appel synchrone de game-service par son nom Eureka
@FeignClient(name = "game-service")
public interface GameClient {

    record Game(Long id, String title, String category, int minLevel, boolean active) {}

    record Session(Long id, String childId, int score, Long gameId) {}

    @GetMapping("/games/games")
    List<Game> games();

    // exige un jeton admin ou specialist
    @GetMapping("/games/sessions")
    List<Session> sessions();
}
