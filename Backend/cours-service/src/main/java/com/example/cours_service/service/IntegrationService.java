package com.example.cours_service.service;

import com.example.cours_service.client.EventClient;
import com.example.cours_service.client.GameClient;
import com.example.cours_service.domain.Competence;
import com.example.cours_service.domain.Course;
import com.example.cours_service.domain.CourseAssignment;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.repository.CourseAssignmentRepository;
import com.example.cours_service.repository.CourseRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

// Les 4 fonctionnalités synchrones de cours-service
@Service
public class IntegrationService {

    private static final int PASS_AVERAGE = 60;

    public record RecommendedGames(Long childId, String competence, int mastery, int level,
                                   List<GameClient.Game> games) {}

    public record EventsForLoad(Long childId, long activeCourses, int maxEvents, List<EventClient.Event> events) {}

    public record ActivityPack(Long courseId, String title, String category,
                               List<GameClient.Game> games, List<EventClient.Event> events) {}

    public record Validation(Long assignmentId, String status, double average, int sessions,
                             List<EventClient.Event> nextEvents) {}

    private final CourseRepository courses;
    private final CourseAssignmentRepository assignments;
    private final CompetenceRepository competences;
    private final GameClient gameClient;
    private final EventClient eventClient;

    public IntegrationService(CourseRepository courses, CourseAssignmentRepository assignments,
                              CompetenceRepository competences, GameClient gameClient, EventClient eventClient) {
        this.courses = courses;
        this.assignments = assignments;
        this.competences = competences;
        this.gameClient = gameClient;
        this.eventClient = eventClient;
    }

    // S1 (game) : jeux pour travailler la compétence la plus faible de l'enfant
    public RecommendedGames recommendedGames(Long childId) {
        Competence weakest = competences.findByChildId(childId).stream()
                .min(Comparator.comparingInt(Competence::getMastery))
                .orElseThrow(() -> new ResourceNotFoundException("Aucune compétence pour l'enfant " + childId));
        int level = CompetenceProgressService.level(weakest.getMastery());
        List<GameClient.Game> games = gamesOf(weakest.getName()).stream()
                .filter(g -> g.active() && g.minLevel() <= level)
                .sorted(Comparator.comparingInt(GameClient.Game::minLevel).reversed())
                .toList();
        return new RecommendedGames(childId, weakest.getName(), weakest.getMastery(), level, games);
    }

    // S2 (event) : plus l'enfant a de cours en cours, moins on lui propose d'événements
    public EventsForLoad eventsForLoad(Long childId) {
        long active = assignments.findByChildId(childId).stream()
                .filter(a -> !"DONE".equalsIgnoreCase(a.getStatus()) && a.getProgress() < 100)
                .count();
        int max = active >= 3 ? 1 : active >= 1 ? 2 : 4;
        List<EventClient.Event> events = remote("event-server",
                () -> eventClient.recommendations(String.valueOf(childId)));
        return new EventsForLoad(childId, active, max, events.stream().limit(max).toList());
    }

    // S3 (game + event) : jeux de la catégorie du cours, et événements à venir qui utilisent ces jeux
    public ActivityPack activityPack(Long courseId) {
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + courseId));
        List<GameClient.Game> games = gamesOf(course.getCategory());
        return new ActivityPack(courseId, course.getTitle(), course.getCategory(), games, upcomingWith(games));
    }

    // S4 (game + event) : le cours est validé seulement si la moyenne de l'enfant aux jeux est suffisante
    public Validation validate(Long assignmentId) {
        CourseAssignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("CourseAssignment not found with id " + assignmentId));
        if ("DONE".equalsIgnoreCase(assignment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce cours est déjà validé");
        }
        Course course = courses.findById(assignment.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + assignment.getCourseId()));

        List<GameClient.Game> games = gamesOf(course.getCategory());
        Set<Long> gameIds = games.stream().map(GameClient.Game::id).collect(Collectors.toSet());
        String child = String.valueOf(assignment.getChildId());
        List<GameClient.Session> played = remote("game-service", gameClient::sessions).stream()
                .filter(s -> child.equals(s.childId()) && gameIds.contains(s.gameId()))
                .toList();
        double average = played.stream().mapToInt(GameClient.Session::score).average().orElse(0);
        if (played.isEmpty() || average < PASS_AVERAGE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Validation refusée : " + played.size()
                    + " partie(s) en '" + course.getCategory() + "', moyenne " + Math.round(average)
                    + ", minimum " + PASS_AVERAGE);
        }
        // tous les appels distants sont terminés avant l'écriture
        List<EventClient.Event> next = upcomingWith(games);
        assignment.setStatus("DONE");
        assignment.setProgress(100);
        assignments.save(assignment);
        return new Validation(assignmentId, "DONE", average, played.size(), next);
    }

    private List<GameClient.Game> gamesOf(String category) {
        return remote("game-service", gameClient::games).stream()
                .filter(g -> g.category() != null && g.category().equalsIgnoreCase(category))
                .toList();
    }

    private List<EventClient.Event> upcomingWith(List<GameClient.Game> games) {
        Set<Long> ids = games.stream().map(GameClient.Game::id).collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now();
        return remote("event-server", eventClient::events).stream()
                .filter(e -> e.startAt() != null && e.startAt().isAfter(now))
                .filter(e -> e.linkedGameIds() != null && e.linkedGameIds().stream().anyMatch(ids::contains))
                .sorted(Comparator.comparing(EventClient.Event::startAt))
                .toList();
    }

    // un service arrêté donne un 503 clair, un rôle insuffisant un 403
    private static <T> List<T> remote(String service, Supplier<List<T>> call) {
        List<T> result;
        try {
            result = call.get();
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, service + " refuse ce compte", e);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, service + " indisponible", e);
        }
        return result == null ? List.of() : result;
    }
}
