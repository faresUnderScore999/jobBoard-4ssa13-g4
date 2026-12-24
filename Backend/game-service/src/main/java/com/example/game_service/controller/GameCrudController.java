package com.example.game_service.controller;

import com.example.game_service.client.EventClient;
import com.example.game_service.model.Game;
import com.example.game_service.model.Level;
import com.example.game_service.model.Session;
import com.example.game_service.service.GameService;
import com.example.game_service.service.LevelService;
import com.example.game_service.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/games")
@Tag(name = "Games", description = "CRUD operations for games")
public class GameCrudController {

    private final GameService gameService;
    private final LevelService levelService;
    private final SessionService sessionService;

    public GameCrudController(GameService gameService,
                              LevelService levelService,
                              SessionService sessionService) {
        this.gameService = gameService;
        this.levelService = levelService;
        this.sessionService = sessionService;
    }

    @GetMapping
    @Operation(summary = "List all games", description = "Retrieve a list of all available games.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved games",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Game.class))))
    })
    public List<Game> list() {
        return gameService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a game by ID", description = "Retrieve a single game by its ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Game found",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Game.class))),
        @ApiResponse(responseCode = "404", description = "Game not found")
    })
    public Game get(@Parameter(description = "ID of the game to retrieve") @PathVariable Long id) {
        return gameService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new game", description = "Create and persist a new game.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Game created",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Game.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public Game create(@RequestBody Game game) {
        return gameService.create(game);
    }

    @GetMapping("/{id}/events")
    @Operation(summary = "List past and upcoming events associated with a game")
    public List<EventClient.Event> associatedEvents(@PathVariable Long id) {
        return gameService.associatedEvents(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing game", description = "Update an existing game by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Game updated",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Game.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Game not found")
    })
    public Game update(@Parameter(description = "ID of the game to update") @PathVariable Long id,
                       @RequestBody GameService.Update update) {
        return gameService.update(id, update);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a game by ID", description = "Delete an existing game by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Game deleted"),
        @ApiResponse(responseCode = "409", description = "Game is linked to an event"),
        @ApiResponse(responseCode = "503", description = "Event links could not be verified"),
        @ApiResponse(responseCode = "404", description = "Game not found")
    })
    public void delete(@Parameter(description = "ID of the game to delete") @PathVariable Long id) {
        gameService.delete(id);
    }

    @PostMapping("/activate")
    @Operation(summary = "Activate games by IDs", description = "Marks the given game IDs as active if they are not already.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Games activated",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Game.class)))),
        @ApiResponse(responseCode = "404", description = "Some games not found")
    })
    public List<Game> activate(@RequestBody List<Long> gameIds) {
        return gameService.activateGames(gameIds);
    }

    @GetMapping("/{gameId}/levels")
    @Operation(summary = "List all levels of a game", description = "Retrieve all levels belonging to a specific game.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Levels retrieved",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Level.class)))),
        @ApiResponse(responseCode = "404", description = "Game not found")
    })
    public List<Level> listLevels(@Parameter(description = "ID of the parent game") @PathVariable Long gameId) {
        return levelService.findByGameId(gameId);
    }

    @GetMapping("/{gameId}/sessions")
    @Operation(summary = "List all sessions of a game", description = "Retrieve all play sessions belonging to a specific game.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Sessions retrieved",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Session.class)))),
        @ApiResponse(responseCode = "404", description = "Game not found")
    })
    public List<Session> listSessions(@Parameter(description = "ID of the parent game") @PathVariable Long gameId) {
        return sessionService.findByGameId(gameId);
    }
}
