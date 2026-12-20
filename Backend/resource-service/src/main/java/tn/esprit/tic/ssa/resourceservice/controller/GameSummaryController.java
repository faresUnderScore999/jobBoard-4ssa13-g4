package tn.esprit.tic.ssa.resourceservice.controller;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.client.GameClient;
import tn.esprit.tic.ssa.resourceservice.dto.GameSessionDto;
import tn.esprit.tic.ssa.resourceservice.service.KeycloakUserService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/game-summary")
public class GameSummaryController {

    private final GameClient gameClient;
    private final KeycloakUserService keycloakUserService;

    @GetMapping("/me")
    public GameSummaryDto getMySummary() {

        var user = keycloakUserService.getCurrentUser();

        List<GameSessionDto> sessions;

        try {
            sessions = gameClient.getMySessions();

        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Game Service indisponible");
        }

        if (sessions == null || sessions.stream().anyMatch(
                session -> session == null
                        || !user.getKeycloakUserId()
                        .equals(session.childId()))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Reponse Game Service invalide");
        }

        var average = sessions.stream()
                .mapToInt(GameSessionDto::score)
                .average();

        return new GameSummaryDto(
                sessions.size(),
                average.isPresent()
                        ? average.getAsDouble()
                        : null
        );
    }

    public record GameSummaryDto(
            int totalGameSessions,
            Double averageGameScore
    ) {
    }
}