package com.example.game_service.controller;

import com.example.game_service.model.Reward;
import com.example.game_service.service.RewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/games/rewards")
@Tag(name = "Rewards", description = "CRUD operations for rewards (badges/achievements)")
public class RewardController {

    private final RewardService service;

    public RewardController(RewardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List all rewards", description = "Retrieve a list of all available rewards.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved rewards",
            content = @io.swagger.v3.oas.annotations.media.Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Reward.class))))
    })
    public List<Reward> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a reward by ID", description = "Retrieve a single reward by its ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Reward found",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Reward.class))),
        @ApiResponse(responseCode = "404", description = "Reward not found")
    })
    public Reward get(@Parameter(description = "ID of the reward to retrieve") @PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new reward", description = "Create and persist a new reward.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Reward created",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Reward.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public Reward create(@RequestBody Reward reward) {
        return service.create(reward);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing reward", description = "Update an existing reward by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Reward updated",
            content = @io.swagger.v3.oas.annotations.media.Content(schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = Reward.class))),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Reward not found")
    })
    public Reward update(@Parameter(description = "ID of the reward to update") @PathVariable Long id,
                         @RequestBody Reward reward) {
        return service.update(id, reward);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a reward by ID", description = "Delete an existing reward by ID.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Reward deleted"),
        @ApiResponse(responseCode = "404", description = "Reward not found")
    })
    public void delete(@Parameter(description = "ID of the reward to delete") @PathVariable Long id) {
        service.delete(id);
    }
}
