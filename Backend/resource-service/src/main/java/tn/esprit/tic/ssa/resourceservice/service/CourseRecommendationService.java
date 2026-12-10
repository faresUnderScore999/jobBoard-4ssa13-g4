
package tn.esprit.tic.ssa.resourceservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.client.CourseClient;
import tn.esprit.tic.ssa.resourceservice.dto.CourseDto;
import tn.esprit.tic.ssa.resourceservice.dto.RecommendationDto;
import tn.esprit.tic.ssa.resourceservice.model.Category;
import tn.esprit.tic.ssa.resourceservice.model.Resource;
import tn.esprit.tic.ssa.resourceservice.repository.CategoryRepository;
import tn.esprit.tic.ssa.resourceservice.repository.ResourceRepository;

import java.time.LocalDateTime;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseRecommendationService {

    private final CourseClient courseClient;
    private final ResourceRepository resourceRepository;
    private final CategoryRepository categoryRepository;

    public List<RecommendationDto> recommendByCourse(Long courseId) {

        if (courseId == null || courseId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identifiant du cours invalide");
        }

        // 1. Communication synchrone avec Cours Service
        CourseDto course;

        try {
            course = courseClient.getCourseById(courseId);
        } catch (FeignException e) {

            if (e.status() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cours introuvable");
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Cours Service indisponible");
        }

        if (course == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cours introuvable");
        }

        if (course.getAgeMin() < 0
                || course.getAgeMax() < course.getAgeMin()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Tranche d'age du cours invalide");
        }

        // 2. Recuperation des categories locales
        Map<String, String> categories =
                categoryRepository.findAll()
                        .stream()
                        .collect(Collectors.toMap(
                                Category::getId,
                                c -> normalize(c.getName()),
                                (a, b) -> a
                        ));

        // 3. Filtrage et classement
        return resourceRepository.findAll()
                .stream()
                .filter(resource ->
                        resource.getAgeMin() <= course.getAgeMax()
                                && resource.getAgeMax() >= course.getAgeMin())
                .map(resource ->
                        calculateScore(resource, course, categories))
                .filter(result -> result.getScore() > 0)
                .sorted(Comparator
                        .comparingInt(RecommendationDto::getScore)
                        .reversed())
                .limit(10)
                .toList();
    }

    private RecommendationDto calculateScore(
            Resource resource,
            CourseDto course,
            Map<String, String> categories) {

        int score = 0;
        List<String> reasons = new ArrayList<>();

        // Categorie correspondante : +40
        String resourceCategory = categories.getOrDefault(
                resource.getCategoryId(), "");

        String courseCategory = normalize(course.getCategory());

        if (!courseCategory.isBlank()
                && courseCategory.equals(resourceCategory)) {

            score += 40;
            reasons.add("Categorie adaptee au cours");
        }

        // Niveau correspondant : +30
        if (resource.getLevel() != null
                && !normalize(course.getLevel()).isBlank()
                && normalize(resource.getLevel().name())
                .equals(normalize(course.getLevel()))) {

            score += 30;
            reasons.add("Niveau adapte au cours");
        }

        // Mots-cles correspondants : +20
        Set<String> courseKeywords = keywords(course.getTitle());

        Set<String> resourceKeywords = keywords(
                normalize(resource.getTitle()) + " "
                        + normalize(resource.getDescription()));

        if (!Collections.disjoint(
                courseKeywords, resourceKeywords)) {

            score += 20;
            reasons.add("Contenu en relation avec le cours");
        }

        // Ressource recente : +10
        LocalDateTime now = LocalDateTime.now();

        if (resource.getCreatedAt() != null
                && !resource.getCreatedAt()
                .isBefore(now.minusDays(30))
                && !resource.getCreatedAt().isAfter(now)) {

            score += 10;
            reasons.add("Ressource recente");
        }

        return new RecommendationDto(resource, score, reasons);
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return Normalizer.normalize(
                        value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private Set<String> keywords(String value) {

        Set<String> stopWords = Set.of(
                "pour", "dans", "avec", "sans",
                "cours", "guide", "apprendre",
                "enfant", "enfants", "les", "des"
        );

        return Arrays.stream(
                        normalize(value).split("[^a-z0-9]+"))
                .filter(word -> word.length() >= 4)
                .filter(word -> !stopWords.contains(word))
                .collect(Collectors.toSet());
    }
}
