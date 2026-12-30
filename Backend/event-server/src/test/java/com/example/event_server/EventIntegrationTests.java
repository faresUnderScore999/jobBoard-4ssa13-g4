package com.example.event_server;

import com.example.event_server.dto.EventDto;
import com.example.event_server.entity.Event;
import com.example.event_server.entity.EventType;
import com.example.event_server.entity.Registration;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.EventTypeRepository;
import com.example.event_server.repository.RegistrationRepository;
import com.example.event_server.service.EventIntegrationService;
import com.sun.net.httpserver.HttpServer;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "events.time-zone=Africa/Tunis")
@Transactional
class EventIntegrationTests {
    static HttpServer server;
    @Autowired EventIntegrationService service;
    @Autowired EventRepository events;
    @Autowired EventTypeRepository types;
    @Autowired RegistrationRepository registrations;
    @Autowired EntityManager entityManager;
    EventType type;

    @DynamicPropertySource
    static void clients(DynamicPropertyRegistry properties) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String json = switch (path) {
                case "/schedule/child" -> "[{\"start_at\":\"2099-01-01T09:00:00.000Z\",\"entry_type\":\"appointment\"}]";
                case "/cours/courses/5" -> "{\"id\":5,\"title\":\"Drawing\"}";
                case "/cours/courses/8" -> "{\"id\":8}";
                case "/games/games/2" -> "{\"id\":2,\"title\":\"Colors\",\"active\":false}";
                case "/consultations/specialists" -> "Bearer test".equals(exchange.getRequestHeaders().getFirst("Authorization"))
                        ? "[{\"id\":\"00000000-0000-0000-0000-000000000001\",\"firstName\":\"Sam\",\"modes\":[\"EN_LIGNE\"]}]" : "{}";
                default -> "{}";
            };
            int code = path.equals("/cours/courses/99") ? 404 : json.equals("{}") ? 503 : 200;
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        for (String name : List.of("cours-service", "schedule-service", "game-service", "consultation-service")) {
            properties.add("spring.cloud.openfeign.client.config." + name + ".url",
                    () -> "http://127.0.0.1:" + server.getAddress().getPort());
        }
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @BeforeEach
    void setup() {
        type = new EventType();
        type.setName("Workshop");
        types.save(type);
    }

    Event event(String date) {
        Event e = new Event();
        e.setEventType(type);
        e.setCapacity(2);
        e.setLocation("Studio");
        e.setTitle("Workshop");
        e.setStartAt(LocalDateTime.parse(date));
        return events.save(e);
    }

    void register(Event e, String child, String status) {
        Registration r = new Registration();
        r.setEvent(e);
        r.setUserId(child);
        r.setStatus(status);
        registrations.save(r);
    }

    @Test
    void followUpForwardsCredentialsAndWorksWithoutGames() {
        Event e = event("2020-01-01T10:00");
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.followUp(e.getId(), "Bearer test")).getStatusCode().value());
        e.getLinkedCourseIds().addAll(List.of(8L, 5L));
        entityManager.flush();
        entityManager.clear();
        var result = service.followUp(e.getId(), "Bearer test");
        assertEquals("Drawing", result.course().title());
        assertEquals("Sam", result.specialists().getFirst().firstName());
        assertEquals(List.of("EN_LIGNE"), result.specialists().getFirst().modes());
    }

    @Test
    void activityPackRequiresBothLinksAndUsesLowestIds() {
        Event e = event("2099-01-01T10:00");
        Long id = e.getId();
        e.getLinkedCourseIds().addAll(List.of(8L, 5L));
        entityManager.flush();
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.activityPack(id)).getStatusCode().value());
        e.setLinkedGameIds(new java.util.ArrayList<>(List.of(7L, 2L)));
        entityManager.flush();
        entityManager.clear();
        var pack = service.activityPack(id);
        assertEquals("Drawing", pack.course().title());
        assertEquals("Colors", pack.game().title());
        assertFalse(pack.game().active());
        assertEquals(2, events.findByIdWithLinkedGames(id).orElseThrow().getLinkedGameIds().size());
    }

    @Test
    void unlinkRemovesOnlyTheTargetGameAcrossPastAndFutureEvents() {
        Event past = event("2000-01-01T10:00");
        Event future = event("2099-01-01T10:00");
        past.setLinkedGameIds(new java.util.ArrayList<>(List.of(5L, 8L)));
        future.setLinkedGameIds(new java.util.ArrayList<>(List.of(5L)));
        entityManager.flush();
        entityManager.clear();
        assertEquals(2, events.findByGameId(5L).size());
        assertTrue(events.existsByGameId(5L));
        assertEquals(2, events.unlinkGame(5L));
        assertEquals(0, events.unlinkGame(5L));
        assertFalse(events.existsByGameId(5L));
        assertTrue(events.existsByGameId(8L));
        assertTrue(events.existsById(future.getId()));
    }

    @Test
    void filtersPastFullRegisteredAndExactConflicts() {
        event("2000-01-01T10:00");
        event("2099-01-01T10:00");
        Event free = event("2099-01-01T10:01");
        register(free, "child", "CANCELLED");
        register(free, "other", "PENDING");
        register(event("2099-01-01T11:00"), "child", "PENDING");
        Event full = event("2099-01-01T12:00");
        register(full, "other", "PENDING");
        register(full, "another", "CONFIRMED");
        assertEquals(List.of(free.getId()), service.recommend("child").stream().map(EventDto::id).toList());
    }

    @Test
    void validatesAndPersistsMultipleCourses() {
        Long id = event("2099-01-01T10:00").getId();
        service.link(id, 5L);
        assertEquals(List.of(5L, 8L), service.link(id, 8L).linkedCourseIds());
        entityManager.flush();
        entityManager.clear();
        assertEquals(java.util.Set.of(5L, 8L), events.findById(id).orElseThrow().getLinkedCourseIds());
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> service.link(id, 5L)).getStatusCode().value());
    }

    @Test
    void distinguishesMissingCoursesFromUnavailableServices() {
        Long id = event("2099-01-01T10:00").getId();
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.link(id, 99L)).getStatusCode().value());
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> service.link(id, 77L)).getStatusCode().value());
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> service.recommend("offline")).getStatusCode().value());
        assertTrue(events.findById(id).orElseThrow().getLinkedCourseIds().isEmpty());
    }
}
