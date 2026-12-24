package com.example.game_service;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/games")
@Tag(name = "Health", description = "Health check endpoints")
public class GameController {

    @GetMapping("/ping")
    @Operation(summary = "Liveness check", description = "Returns a simple message confirming the service is up.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Service is up",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = String.class)))
    })
    public String ping() {
        return "game-service is up";
    }

}