package com.example.consultation_service.client;

import com.example.consultation_service.dto.GameDto;
import com.example.consultation_service.dto.SessionDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

// Appel de game-service par son nom Eureka
@FeignClient(name = "game-service")
public interface GameClient {

    @GetMapping("/games/sessions")
    List<SessionDto> getSessions();

    @GetMapping("/games/games")
    List<GameDto> getGames();
}