package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import tn.esprit.tic.ssa.resourceservice.dto.PedagogicalReportDto;
import tn.esprit.tic.ssa.resourceservice.service.PedagogicalReportService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/pedagogical-report")
public class PedagogicalReportController {

    private final PedagogicalReportService reportService;

    @GetMapping("/{childId}")
    public PedagogicalReportDto getReport(
            @PathVariable("childId") Long childId) {

        return reportService.generateReport(childId);
    }
}