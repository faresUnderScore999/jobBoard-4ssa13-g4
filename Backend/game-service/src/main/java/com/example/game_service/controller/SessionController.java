package com.example.game_service.controller;

import com.example.game_service.model.Session;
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
@RequestMapping("/games/sessions")
@Tag(name = "Sessions", description = "CRUD operations for play sessions")
public class SessionController {

    private final SessionService service;

    public SessionController(SessionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all sessions", description = "Retrieve all play sessions. Optionally filter by gameId.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved sessions",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Session.class))))
    })
    public List<Session> list(@Parameter(description = "Optional filter: ID of the parent game") @RequestParam(required = false) Long gameId) {
        if (gameId != null) {
            return service.findByGameId(gameId);
        }
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a session by ID", description = "Retrieve a single play session by its ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Session found",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Session.class))),
        @ApiResponse(responseCode = "404", description = "Session not found")
    })
    public Session get(@Parameter(description = "ID of the session to retrieve") @PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record a new play session", description = "Create and persist a new play session.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Session created",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Session.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Related game or reward not found")
    })
    public Session create(@RequestBody Session session) {
        return service.create(session);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing session", description = "Update an existing play session by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Session updated",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Session.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Session not found")
    })
    public Session update(@Parameter(description = "ID of the session to update") @PathVariable Long id,
                          @RequestBody Session session) {
        return service.update(id, session);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a session by ID", description = "Delete an existing play session by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Session deleted"),
        @ApiResponse(responseCode = "404", description = "Session not found")
    })
    public void delete(@Parameter(description = "ID of the session to delete") @PathVariable Long id) {
        service.delete(id);
    }
}
