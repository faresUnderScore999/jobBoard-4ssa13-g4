package tn.esprit.tic.ssa.resourceservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.client.*;
import tn.esprit.tic.ssa.resourceservice.dto.*;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PedagogicalReportService {

    private final AuthUserClient authUserClient;
    private final CourseClient courseClient;
    private final GameClient gameClient;
    private final ResourceRepository resourceRepository;

    public PedagogicalReportDto generateReport(
            Long childId, String authorization) {

        if (childId == null || childId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identifiant enfant invalide");
        }

        UserProfileDto user;

        try {
            user = authUserClient.getCurrentUser(authorization);
        } catch (FeignException e) {
            if (e.status() == 401) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED);
            }

            if (e.status() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN);
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Auth User Service indisponible");
        }

        if (user == null || !user.isActive()
                || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces reserve aux administrateurs");
        }

        List<EvaluationResultDto> evaluations;

        try {
            evaluations =
                    courseClient.getEvaluationResultsByChild(childId);
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Cours Service indisponible");
        }

        if (evaluations == null) {
            evaluations = List.of();
        }

        PedagogicalReportDto report =
                new PedagogicalReportDto();

        report.setChildId(childId);
        report.setRequestedBy(user.getEmail());
        report.setTotalEvaluations(evaluations.size());

        report.setAverageEvaluationScore(null);
        report.setAverageGameScore(null);
        report.setGlobalScore(null);

        report.setPerformanceLevel("EN_ATTENTE");

        report.setStrengths(List.of());
        report.setDifficulties(List.of());
        report.setRecommendedResources(List.of());

        report.setRecommendation(
                "Rapport partiel : analyse des scores en attente");

        return report;
    }
}