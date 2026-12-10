
package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.model.ResourceStatistics;
import tn.esprit.tic.ssa.resourceservice.service.ResourceStatisticsService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/statistics")
public class ResourceStatisticsController {

    private final ResourceStatisticsService statisticsService;

    @GetMapping("/{resourceId}")
    public ResourceStatistics getStatistics(
            @PathVariable String resourceId) {

        return statisticsService.getStatistics(resourceId);
    }
}
