
package tn.esprit.tic.ssa.resourceservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.client.AuthUserClient;
import tn.esprit.tic.ssa.resourceservice.client.CourseClient;
import tn.esprit.tic.ssa.resourceservice.dto.*;

import java.util.*;

@Service
@RequiredArgsConstructor
public class LearningPlanService {

    private final AuthUserClient authUserClient;
    private final CourseClient courseClient;
    private final CourseRecommendationService recommendationService;

    public LearningPlanDto generatePlan(
            Long childId,
            String authorization) {

        if (childId == null || childId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identifiant enfant invalide");
        }

        // 1. Communication synchrone avec Auth User Service
        UserProfileDto user;

        try {
            user = authUserClient.getCurrentUser(authorization);
        } catch (FeignException e) {
            throw handleFeignError(e, "Auth User Service");
        }

        if (user == null || !user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Utilisateur inactif ou introuvable");
        }

        // Autorisation provisoire : ADMIN uniquement
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces reserve aux administrateurs");
        }

        // 2. Communication synchrone avec Cours Service
        List<CourseAssignmentDto> assignments;
        List<CompetenceDto> competences;

        try {
            assignments = courseClient.getAssignmentsByChild(childId);
            competences = courseClient.getCompetencesByChild(childId);
        } catch (FeignException e) {
            throw handleFeignError(e, "Cours Service");
        }

        if (assignments == null) {
            assignments = Collections.emptyList();
        }

        if (competences == null) {
            competences = Collections.emptyList();
        }

        // 3. Calcul de la progression moyenne
        int averageProgress = (int) Math.round(
                assignments.stream()
                        .mapToInt(CourseAssignmentDto::getProgress)
                        .average()
                        .orElse(0)
        );

        // 4. Calcul de la maitrise moyenne
        int averageMastery = (int) Math.round(
                competences.stream()
                        .mapToInt(CompetenceDto::getMastery)
                        .average()
                        .orElse(0)
        );

        // 5. Identification des competences faibles
        List<CompetenceDto> weakCompetences =
                competences.stream()
                        .filter(c -> c.getMastery() < 50)
                        .sorted(Comparator.comparingInt(
                                CompetenceDto::getMastery))
                        .toList();

        // 6. Construction du plan personnalise
        List<LearningPlanItemDto> items = new ArrayList<>();

        for (CourseAssignmentDto assignment : assignments) {

            if (assignment.getProgress() >= 100) {
                continue;
            }

            CourseDto course;

            try {
                course = courseClient.getCourseById(
                        assignment.getCourseId());
            } catch (FeignException e) {
                throw handleFeignError(e, "Cours Service");
            }

            if (course == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Cours affecte introuvable");
            }

            String priority = calculatePriority(
                    assignment.getProgress());

            // Reutilisation de la fonctionnalite F2
            List<RecommendationDto> resources =
                    recommendationService
                            .recommendByCourse(course.getId())
                            .stream()
                            .limit(3)
                            .toList();

            items.add(new LearningPlanItemDto(
                    course.getId(),
                    course.getTitle(),
                    assignment.getProgress(),
                    priority,
                    resources
            ));
        }

        // Les cours les moins avances passent en premier
        items.sort(Comparator.comparingInt(
                LearningPlanItemDto::getProgress));

        // 7. Recommandation pedagogique globale
        String recommendation;

        if (assignments.isEmpty()) {
            recommendation = "Aucun cours affecte a cet enfant.";
        } else if (items.isEmpty()) {
            recommendation = "Tous les cours sont termines.";
        } else if (!weakCompetences.isEmpty()) {
            recommendation =
                    "Renforcer en priorite les competences faibles "
                            + "et les cours les moins avances.";
        } else if (averageProgress < 40) {
            recommendation =
                    "Accompagner davantage l'enfant "
                            + "dans ses cours prioritaires.";
        } else if (averageProgress < 70) {
            recommendation =
                    "Poursuivre les cours avec "
                            + "des ressources complementaires.";
        } else {
            recommendation =
                    "Consolider les acquis et terminer "
                            + "les cours restants.";
        }

        // 8. Retour du plan consolide
        return new LearningPlanDto(
                childId,
                user.getEmail(),
                user.getRole(),
                averageProgress,
                averageMastery,
                weakCompetences,
                items,
                recommendation
        );
    }

    private String calculatePriority(int progress) {

        if (progress < 40) {
            return "HAUTE";
        }

        if (progress < 70) {
            return "MOYENNE";
        }

        return "FAIBLE";
    }

    private ResponseStatusException handleFeignError(
            FeignException e,
            String serviceName) {

        return switch (e.status()) {
            case 401 -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentification invalide ou expiree");

            case 403 -> new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces refuse par " + serviceName);

            case 404 -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Donnees introuvables dans " + serviceName);

            default -> new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    serviceName + " indisponible");
        };
    }
}
