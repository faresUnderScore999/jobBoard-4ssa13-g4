package com.example.game_service.controller;

import com.example.game_service.client.CourseClient;
import com.example.game_service.client.ResourceClient;
import feign.FeignException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.function.Supplier;

@RestController
@RequestMapping("/games")
@Tag(name = "Learning", description = "Course and exercise catalogs for the Games page")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@ApiResponse(responseCode = "200", description = "Catalog entries, or an empty array", useReturnTypeSchema = true)
@ApiResponse(responseCode = "502", description = "Upstream response body missing", content = @Content)
@ApiResponse(responseCode = "503", description = "Catalog request failed", content = @Content)
public class LearningController {
    private final CourseClient courses;
    private final ResourceClient resources;

    public LearningController(CourseClient courses, ResourceClient resources) {
        this.courses = courses;
        this.resources = resources;
    }

    @GetMapping("/courses")
    @Operation(summary = "List courses", description = "Reads GET /cours/courses from cours-service synchronously. No token required.")
    public List<CourseClient.Course> courses() {
        return fetch(courses::courses);
    }

    @GetMapping("/exercises")
    @Operation(summary = "List exercises", description = "Forwards the bearer token to resource-service and requests only EXERCISE resources.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    public List<ResourceClient.Exercise> exercises(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return fetch(() -> resources.resources("EXERCISE", "Bearer " + jwt.getTokenValue()));
    }

    private static <T> List<T> fetch(Supplier<List<T>> request) {
        try {
            var result = request.get();
            if (result == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Missing catalog response");
            }
            return result;
        } catch (FeignException ex) {
            if (ex.status() == 401 || ex.status() == 403) {
                throw new ResponseStatusException(HttpStatus.valueOf(ex.status()));
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog unavailable", ex);
        }
    }
}
