package tn.esprit.tic.ssa.resourceservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.dto.RecommendationDto;
import tn.esprit.tic.ssa.resourceservice.service.CourseRecommendationService;

import java.util.List;

@RestController
@RequestMapping("/api/resources/recommendations/course")
@RequiredArgsConstructor
@Tag(
        name = "Course Recommendations",
        description = "Recommandations de ressources par cours"
)
public class CourseRecommendationController {

    private final CourseRecommendationService service;

    @GetMapping("/{courseId}")
    @Operation(
            summary = "Recommander des ressources pour un cours"
    )
    public List<RecommendationDto> recommend(
            @PathVariable("courseId") Long courseId) {

        return service.recommendByCourse(courseId);
    }
}