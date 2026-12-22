package com.example.consultation_service.service;

import com.example.consultation_service.client.CoursClient;
import com.example.consultation_service.client.GameClient;
import com.example.consultation_service.dto.CompetenceDto;
import com.example.consultation_service.dto.GameDto;
import com.example.consultation_service.dto.RecommendationResponse;
import com.example.consultation_service.dto.RecommendationResponse.SpecialistSummary;
import com.example.consultation_service.dto.SessionDto;
import com.example.consultation_service.entity.Specialty;
import com.example.consultation_service.repository.SpecialistRepository;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final int WEAK_LIMIT = 50;

    private final CoursClient coursClient;
    private final GameClient gameClient;
    private final SpecialistRepository specialistRepository;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public RecommendationService(CoursClient coursClient, GameClient gameClient,
                                 SpecialistRepository specialistRepository,
                                 CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.coursClient = coursClient;
        this.gameClient = gameClient;
        this.specialistRepository = specialistRepository;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    // S4 : recommandation de spécialiste (cours-service + game-service), protégée par circuit breaker
    public RecommendationResponse recommend(String childId) {
        Long numericChildId = toLong(childId);
        Map<Specialty, Integer> scores = new EnumMap<>(Specialty.class);
        List<String> reasons = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();

        // 1. cours-service : compétences faibles (fallback = liste vide)
        List<CompetenceDto> competences = callWithBreaker("cours-service",
                () -> coursClient.getCompetencesByChild(numericChildId), unavailable);

        for (CompetenceDto c : competences) {
            if (c.mastery() < WEAK_LIMIT) {
                Specialty s = specialtyFor(c.name());
                scores.merge(s, 100 - c.mastery(), Integer::sum);
                reasons.add("Compétence faible : " + c.name() + " (" + c.mastery() + "/100) -> " + s);
            }
        }

        // 2. game-service : catégories de jeux faibles (fallback = listes vides)
        List<GameDto> games = callWithBreaker("game-service", gameClient::getGames, unavailable);
        List<SessionDto> sessions = callWithBreaker("game-service", gameClient::getSessions, unavailable);

        Map<Long, String> categoryByGame = games.stream()
                .filter(g -> g.category() != null)
                .collect(Collectors.toMap(GameDto::id, GameDto::category, (a, b) -> a));

        Map<String, Double> averageByCategory = sessions.stream()
                .filter(s -> childId.equals(s.childId()) && categoryByGame.containsKey(s.gameId()))
                .collect(Collectors.groupingBy(s -> categoryByGame.get(s.gameId()),
                        Collectors.averagingInt(SessionDto::score)));

        averageByCategory.forEach((category, average) -> {
            if (average < WEAK_LIMIT) {
                Specialty s = specialtyFor(category);
                scores.merge(s, 100 - average.intValue(), Integer::sum);
                reasons.add("Jeux « " + category + " » : moyenne " + average.intValue() + "/100 -> " + s);
            }
        });

        reasons.addAll(unavailable);

        // 3. aucune difficulté trouvée
        if (scores.isEmpty()) {
            if (!unavailable.isEmpty()) {
                // on ne peut pas conclure : des services manquent
                return new RecommendationResponse(childId, null, "INDETERMINEE", reasons, List.of());
            }
            return new RecommendationResponse(childId, null, "AUCUNE",
                    List.of("Aucune difficulté détectée : pas de consultation spécialisée nécessaire pour l'instant."),
                    List.of());
        }

        // 4. spécialité avec le score le plus élevé + priorité
        Map.Entry<Specialty, Integer> best = Collections.max(scores.entrySet(), Map.Entry.comparingByValue());
        String priority = best.getValue() >= 100 ? "HAUTE" : best.getValue() >= 50 ? "MOYENNE" : "BASSE";

        List<SpecialistSummary> available = specialistRepository.findBySpecialty(best.getKey()).stream()
                .map(sp -> new SpecialistSummary(sp.getId(), sp.getFirstName() + " " + sp.getLastName(), sp.getModes()))
                .toList();

        return new RecommendationResponse(childId, best.getKey(), priority, reasons, available);
    }

    // appel protégé par le circuit breaker : en cas d'échec -> liste vide + raison
    private <T> List<T> callWithBreaker(String service, Supplier<List<T>> call, List<String> unavailable) {
        // le circuit breaker exécute l'appel dans un autre thread :
        // on y recopie l'utilisateur connecté et la requête (pour garder le jeton)
        SecurityContext context = SecurityContextHolder.getContext();
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        Supplier<List<T>> withToken = () -> {
            SecurityContext previousContext = SecurityContextHolder.getContext();
            RequestAttributes previousRequest = RequestContextHolder.getRequestAttributes();
            SecurityContextHolder.setContext(context);
            RequestContextHolder.setRequestAttributes(request);
            try {
                return call.get();
            } finally {
                SecurityContextHolder.setContext(previousContext);
                RequestContextHolder.setRequestAttributes(previousRequest);
            }
        };
        return circuitBreakerFactory.create(service).run(withToken, error -> {
            String state = (error instanceof CallNotPermittedException)
                    ? "circuit OUVERT, appel non tenté"
                    : "service injoignable";
            String message = service + " indisponible (" + state + ") : données non prises en compte";
            if (!unavailable.contains(message)) {
                unavailable.add(message);
            }
            return List.of();
        });
    }

    private Specialty specialtyFor(String label) {
        String l = label.toLowerCase();
        if (l.contains("langag") || l.contains("parole") || l.contains("lecture") || l.contains("communic")) {
            return Specialty.ORTHOPHONISTE;
        }
        if (l.contains("motric") || l.contains("graph") || l.contains("coordin") || l.contains("équilibre") || l.contains("equilibre")) {
            return Specialty.PSYCHOMOTRICIEN;
        }
        if (l.contains("émotion") || l.contains("emotion") || l.contains("attention") || l.contains("comport") || l.contains("social")) {
            return Specialty.PSYCHOLOGUE;
        }
        return Specialty.EDUCATEUR_SPECIALISE;
    }

    private Long toLong(String childId) {
        try {
            return Long.valueOf(childId);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "childId doit être numérique pour interroger cours-service : " + childId);
        }
    }
}