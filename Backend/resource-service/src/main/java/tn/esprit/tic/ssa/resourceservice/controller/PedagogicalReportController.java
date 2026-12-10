package tn.esprit.tic.ssa.resourceservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.dto.PedagogicalReportDto;
import tn.esprit.tic.ssa.resourceservice.service.PedagogicalReportService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resources/pedagogical-report")
public class PedagogicalReportController {

    private final PedagogicalReportService reportService;

    @GetMapping("/{childId}")
    public PedagogicalReportDto getReport(
            @PathVariable("childId") Long childId,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Token JWT obligatoire");
        }

        return reportService.generateReport(
                childId, authorization);
    }
}