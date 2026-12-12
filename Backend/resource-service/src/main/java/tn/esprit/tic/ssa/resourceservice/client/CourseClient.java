
package tn.esprit.tic.ssa.resourceservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.dto.*;

import java.util.List;

@FeignClient(name = "cours-service")
public interface CourseClient {

    // F2
    @GetMapping("/cours/courses/{id}")
    CourseDto getCourseById(
            @PathVariable("id") Long id
    );

    // F3
    @GetMapping("/cours/course-assignments/by-child")
    List<CourseAssignmentDto> getAssignmentsByChild(
            @RequestParam("childId") Long childId
    );

    @GetMapping("/cours/competences/by-child")
    List<CompetenceDto> getCompetencesByChild(
            @RequestParam("childId") Long childId
    );

    // F4
    @GetMapping("/cours/evaluation-results/by-child")
    List<EvaluationResultDto> getEvaluationResultsByChild(
            @RequestParam("childId") Long childId
    );

    @GetMapping("/cours/evaluations/{id}")
    EvaluationDto getEvaluationById(
            @PathVariable("id") Long id
    );
}
