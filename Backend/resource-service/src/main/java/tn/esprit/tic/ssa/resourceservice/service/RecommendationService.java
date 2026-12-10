
package tn.esprit.tic.ssa.resourceservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tic.ssa.resourceservice.client.AuthUserClient;
import tn.esprit.tic.ssa.resourceservice.dto.RecommendationDto;
import tn.esprit.tic.ssa.resourceservice.dto.UserProfileDto;
import tn.esprit.tic.ssa.resourceservice.model.*;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceConsultationRepository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final AuthUserClient authUserClient;
    private final ResourceRepository resourceRepository;
    private final ResourceConsultationRepository consultationRepository;

    public List<RecommendationDto> recommend(
            String authorization, Integer age) {

        if (age != null && (age < 0 || age > 120)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Age invalide");
        }

        // 1. Communication synchrone avec Auth User Service
        UserProfileDto user;

        try {
            user = authUserClient.getCurrentUser(authorization);
        } catch (FeignException e) {
            if (e.status() == 401) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authentification invalide");
            }

            if (e.status() == 403) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Acces refuse");
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Auth User Service indisponible");
        }

        // 2. Verification du compte
        if (user == null || !user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif");
        }

        String role = user.getRole();

        if (role == null || !Set.of(
                "ADMIN", "SPECIALIST", "EDUCATOR",
                "PARENT", "CHILD").contains(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Role utilisateur invalide");
        }

        // 3. Recuperation de l'historique de l'enfant
        Set<String> consultedIds = new HashSet<>();

        boolean hasChildHistory =
                "CHILD".equals(role)
                        && user.getKeycloakUserId() != null
                        && !user.getKeycloakUserId().isBlank();

        if (hasChildHistory) {
            consultedIds.addAll(
                    consultationRepository
                            .findByChildId(user.getKeycloakUserId())
                            .stream()
                            .map(ResourceConsultation::getResourceId)
                            .collect(Collectors.toSet())
            );
        }

        // 4. Filtrage, calcul du score et classement
        return resourceRepository.findAll()
                .stream()
                .filter(resource -> age == null
                        || (age >= resource.getAgeMin()
                        && age <= resource.getAgeMax()))
                .map(resource -> calculateScore(
                        resource, role,
                        consultedIds, hasChildHistory))
                .filter(result -> result.getScore() > 0)
                .sorted(Comparator
                        .comparingInt(RecommendationDto::getScore)
                        .reversed())
                .limit(10)
                .toList();
    }

    private RecommendationDto calculateScore(
            Resource resource,
            String role,
            Set<String> consultedIds,
            boolean hasChildHistory) {

        int score = 0;
        List<String> reasons = new ArrayList<>();

        // Type adapte au role : +40
        if (isPreferredType(resource.getType(), role)) {
            score += 40;
            reasons.add("Type adapte au profil utilisateur");
        }

        // Niveau adapte au role : +30
        if (isPreferredLevel(resource.getLevel(), role)) {
            score += 30;
            reasons.add("Niveau adapte au profil utilisateur");
        }

        // Ressource jamais consultee : +20
        if (hasChildHistory
                && !consultedIds.contains(resource.getId())) {
            score += 20;
            reasons.add("Ressource non consultee");
        }

        // Ressource recente : +10
        LocalDateTime now = LocalDateTime.now();

        if (resource.getCreatedAt() != null
                && !resource.getCreatedAt().isBefore(now.minusDays(30))
                && !resource.getCreatedAt().isAfter(now)) {

            score += 10;
            reasons.add("Ressource recente");
        }

        return new RecommendationDto(resource, score, reasons);
    }

    private boolean isPreferredType(
            ResourceType type, String role) {

        if (type == null) {
            return false;
        }

        return switch (role) {
            case "CHILD" ->
                    type == ResourceType.IMAGE
                            || type == ResourceType.VIDEO
                            || type == ResourceType.EXERCISE;

            case "PARENT" ->
                    type == ResourceType.DOCUMENT
                            || type == ResourceType.VIDEO;

            case "EDUCATOR", "SPECIALIST" ->
                    type == ResourceType.EXERCISE
                            || type == ResourceType.DOCUMENT;

            case "ADMIN" -> true;

            default -> false;
        };
    }

    private boolean isPreferredLevel(
            Level level, String role) {

        if (level == null) {
            return false;
        }

        return switch (role) {
            case "CHILD" -> level == Level.FACILE;

            case "PARENT" ->
                    level == Level.FACILE
                            || level == Level.MOYEN;

            case "SPECIALIST" ->
                    level == Level.MOYEN
                            || level == Level.DIFFICILE;

            case "ADMIN", "EDUCATOR" -> true;

            default -> false;
        };
    }
}
