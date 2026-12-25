package com.example.cours_service.service;

import com.example.cours_service.client.EventClient;
import com.example.cours_service.client.GameClient;
import com.example.cours_service.domain.Course;
import com.example.cours_service.domain.CourseAssignment;
import com.example.cours_service.repository.CompetenceRepository;
import com.example.cours_service.repository.CourseAssignmentRepository;
import com.example.cours_service.repository.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IntegrationServiceTests {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseAssignmentRepository assignments = mock(CourseAssignmentRepository.class);
    private final GameClient games = mock(GameClient.class);
    private final EventClient events = mock(EventClient.class);
    private final IntegrationService service =
            new IntegrationService(courses, assignments, mock(CompetenceRepository.class), games, events);
    private final CourseAssignment assignment = new CourseAssignment();

    @BeforeEach
    void data() {
        Course course = new Course();
        course.setId(1L);
        course.setCategory("communication");
        assignment.setId(9L);
        assignment.setCourseId(1L);
        assignment.setChildId(7L);
        assignment.setStatus("IN_PROGRESS");
        when(courses.findById(1L)).thenReturn(Optional.of(course));
        when(assignments.findById(9L)).thenReturn(Optional.of(assignment));
        when(games.games()).thenReturn(List.of(new GameClient.Game(3L, "Mots", "Communication", 1, true)));
        LocalDateTime now = LocalDateTime.now();
        when(events.events()).thenReturn(List.of(
                new EventClient.Event(1L, "futur", now.plusDays(1), "Tunis", List.of(3L)),
                new EventClient.Event(2L, "passé", now.minusDays(1), "Tunis", List.of(3L)),
                new EventClient.Event(3L, "autre jeu", now.plusDays(1), "Tunis", List.of(8L))));
    }

    private void sessions(GameClient.Session... played) {
        when(games.sessions()).thenReturn(List.of(played));
    }

    @Test
    void packKeepsOnlyFutureEventsUsingTheGames() {
        var pack = service.activityPack(1L);
        assertEquals(List.of("futur"), pack.events().stream().map(EventClient.Event::title).toList());
    }

    @Test
    void validatesWithEnoughAverageAndIgnoresOtherChildren() {
        sessions(new GameClient.Session(1L, "7", 80, 3L), new GameClient.Session(2L, "8", 0, 3L));
        assertEquals(80, service.validate(9L).average());
        assertEquals("DONE", assignment.getStatus());
        verify(assignments).save(assignment);
    }

    @Test
    void refusesLowAverage() {
        sessions(new GameClient.Session(1L, "7", 40, 3L));
        var error = assertThrows(ResponseStatusException.class, () -> service.validate(9L));
        assertEquals(409, error.getStatusCode().value());
        verify(assignments, never()).save(any());
    }

    @Test
    void eventServerDownLeavesAssignmentUnchanged() {
        sessions(new GameClient.Session(1L, "7", 80, 3L));
        when(events.events()).thenThrow(new RuntimeException("down"));
        var error = assertThrows(ResponseStatusException.class, () -> service.validate(9L));
        assertEquals(503, error.getStatusCode().value());
        verify(assignments, never()).save(any());
    }
}
