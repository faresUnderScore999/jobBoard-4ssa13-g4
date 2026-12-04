package com.example.game_service.controller;

import com.example.game_service.model.Level;
import com.example.game_service.service.LevelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/levels")
@Tag(name = "Levels", description = "CRUD operations for game levels")
public class LevelController {

    private final LevelService service;

    public LevelController(LevelService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all levels", description = "Retrieve all levels. Optionally filter by gameId.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved levels",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Level.class))))
    })
    public List<Level> list(@Parameter(description = "Optional filter: ID of the parent game") @RequestParam(required = false) Long gameId) {
        if (gameId != null) {
            return service.findByGameId(gameId);
        }
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a level by ID", description = "Retrieve a single level by its ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Level found",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Level.class))),
        @ApiResponse(responseCode = "404", description = "Level not found")
    })
    public Level get(@Parameter(description = "ID of the level to retrieve") @PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new level", description = "Create and persist a new level.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Level created",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Level.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public Level create(@RequestBody Level level) {
        return service.create(level);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing level", description = "Update an existing level by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Level updated",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Level.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Level not found")
    })
    public Level update(@Parameter(description = "ID of the level to update") @PathVariable Long id,
                        @RequestBody Level level) {
        return service.update(id, level);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a level by ID", description = "Delete an existing level by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Level deleted"),
        @ApiResponse(responseCode = "404", description = "Level not found")
    })
    public void delete(@Parameter(description = "ID of the level to delete") @PathVariable Long id) {
        service.delete(id);
    }
}
