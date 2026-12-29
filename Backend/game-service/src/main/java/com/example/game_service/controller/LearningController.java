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
import java.util.stream.Stream;

@RestController
@RequestMapping("/games")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Missing or invalid bearer token", content = @Content)
@ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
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

    public record CourseView(Long id, String title, String category, String level,
                             int ageMin, int ageMax, List<String> suggestedExercises) {}
    public record ExerciseView(String id, String title, String description, String level,
                               int ageMin, int ageMax, List<String> suggestedCourses) {}

    @GetMapping("/courses")
    @Operation(summary = "List courses with up to three exercise suggestions",
            description = "Reads cours-service and resource-service synchronously and matches overlapping age ranges.")
    public List<CourseView> courses(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        var courseList = fetch(courses::courses);
        var exercises = loadExercises(jwt);
        return courseList.stream().map(c -> new CourseView(c.id(), c.title(), c.category(),
                c.level(), c.ageMin(), c.ageMax(), suggestions(exercises.stream()
                .filter(e -> overlaps(c, e)).map(ResourceClient.Exercise::title)))).toList();
    }

    @GetMapping("/exercises")
    @Operation(summary = "List exercises with up to three course suggestions",
            description = "Reads EXERCISE resources from resource-service and courses from cours-service synchronously and matches overlapping age ranges.")
    public List<ExerciseView> exercises(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        var exercises = loadExercises(jwt);
        var courseList = fetch(courses::courses);
        return exercises.stream().map(e -> new ExerciseView(e.id(), e.title(), e.description(),
                e.level(), e.ageMin(), e.ageMax(), suggestions(courseList.stream()
                .filter(c -> overlaps(c, e)).map(CourseClient.Course::title)))).toList();
    }

    private List<ResourceClient.Exercise> loadExercises(Jwt jwt) {
        return fetch(() -> resources.resources("EXERCISE", "Bearer " + jwt.getTokenValue()));
    }

    private static boolean overlaps(CourseClient.Course course, ResourceClient.Exercise exercise) {
        return Math.max(course.ageMin(), exercise.ageMin()) <= Math.min(course.ageMax(), exercise.ageMax());
    }

    private static List<String> suggestions(Stream<String> titles) {
        return titles.filter(title -> title != null && !title.isBlank()).distinct().limit(3).toList();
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
