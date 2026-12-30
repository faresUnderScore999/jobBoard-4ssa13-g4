package com.example.event_server;

import com.example.event_server.dto.EventDto;
import com.example.event_server.dto.RegistrationDto;
import com.example.event_server.producer.EventProducer;
import com.example.event_server.entity.Event;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.EventTypeRepository;
import com.example.event_server.repository.ScheduleChangeRepository;
import com.example.event_server.entity.ScheduleChange;
import com.example.event_server.repository.RegistrationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/events")
public class EventController {

    private final EventRepository eventRepository;
    private final ScheduleChangeRepository changes;
    private final EventTypeRepository eventTypes;
    private final RegistrationRepository registrationRepository;
    private final EventProducer eventProducer;

    public EventController(EventRepository eventRepository,
                           RegistrationRepository registrationRepository,
                           EventProducer eventProducer, ScheduleChangeRepository changes,
                           EventTypeRepository eventTypes) {
        this.eventRepository = eventRepository;
        this.changes = changes;
        this.eventTypes = eventTypes;
        this.registrationRepository = registrationRepository;
        this.eventProducer = eventProducer;
    }

    public record AssignmentResult(Long eventId, String title, Long assignmentId, Long childId,
                                   java.util.Set<Long> courseIds, java.time.LocalDateTime startAt) {}

    @GetMapping("/assignments/{assignmentId}")
    public ResponseEntity<AssignmentResult> assignmentResult(@PathVariable Long assignmentId) {
        return eventRepository.findByCourseAssignmentId(assignmentId)
                .map(e -> ResponseEntity.ok(new AssignmentResult(e.getId(), e.getTitle(),
                        e.getCourseAssignmentId(), e.getAssignedChildId(), e.getLinkedCourseIds(), e.getStartAt())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/ping")
    public String ping() {
        return "event-server is up";
    }

    @GetMapping("/events")
    public List<EventDto> listEvents() {
        return eventRepository.findAllWithLinkedGames().stream()
                .map(e -> new EventDto(e.getId(), e.getTitle(), e.getStartAt(), e.getLocation(), e.getCapacity(), e.getEventTypeId(), e.getLinkedGameIds(), e.hasActivityPack()))
                .collect(Collectors.toList());
    }

    @GetMapping("/events/by-game/{gameId}")
    public List<EventDto> eventsByGame(@PathVariable Long gameId) {
        return eventRepository.findByGameId(gameId).stream()
                .map(e -> new EventDto(e.getId(), e.getTitle(), e.getStartAt(), e.getLocation(),
                        e.getCapacity(), e.getEventTypeId(), e.getLinkedGameIds(), e.hasActivityPack()))
                .toList();
    }

    public record GameLinkStatus(Long gameId, boolean linked) {}

    @GetMapping("/events/by-game/{gameId}/exists")
    public GameLinkStatus gameLinkStatus(@PathVariable Long gameId) {
        return new GameLinkStatus(gameId, eventRepository.existsByGameId(gameId));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<EventDto> getEvent(@PathVariable Long id) {
        return eventRepository.findByIdWithLinkedGames(id)
                .map(e -> ResponseEntity.ok(new EventDto(e.getId(), e.getTitle(), e.getStartAt(), e.getLocation(), e.getCapacity(), e.getEventTypeId(), e.getLinkedGameIds(), e.hasActivityPack())))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/events")
    public ResponseEntity<EventDto> createEvent(@RequestBody EventDto dto) {
        if (dto.eventTypeId() == null) return ResponseEntity.badRequest().build();
        var type = eventTypes.findById(dto.eventTypeId());
        if (type.isEmpty()) return ResponseEntity.notFound().build();
        Event e = new Event();
        e.setEventType(type.get());
        e.setEventTypeId(dto.eventTypeId());
        e.setTitle(dto.title());
        e.setStartAt(dto.startAt());
        e.setLocation(dto.location());
        e.setCapacity(dto.capacity());
        Event saved = eventRepository.save(e);
        return ResponseEntity.created(URI.create("/events/events/" + saved.getId()))
                .body(new EventDto(saved.getId(), saved.getTitle(), saved.getStartAt(), saved.getLocation(), saved.getCapacity(), saved.getEventTypeId(), saved.getLinkedGameIds(), saved.hasActivityPack()));
    }

    @Transactional
    @PutMapping("/events/{id}")
    public ResponseEntity<EventDto> updateEvent(@PathVariable Long id, @RequestBody EventDto dto) {
        return eventRepository.findById(id)
                .map(e -> {
                    e.setTitle(dto.title());
                    e.setStartAt(dto.startAt());
                    e.setLocation(dto.location());
                    e.setCapacity(dto.capacity());
                    Event saved = eventRepository.save(e);
                    saved.getRegistrations().forEach(r -> changes.save(new ScheduleChange(r, false)));
                    return ResponseEntity.ok(new EventDto(saved.getId(), saved.getTitle(), saved.getStartAt(), saved.getLocation(), saved.getCapacity(), saved.getEventTypeId(), saved.getLinkedGameIds(), saved.hasActivityPack()));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Transactional
    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id) {
        if (!eventRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        registrationRepository.findByEventId(id).forEach(r -> changes.save(new ScheduleChange(r, true)));
        eventRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/events/{eventId}/games")
    public ResponseEntity<Void> linkGamesToEvent(@PathVariable Long eventId,
                                                  @RequestBody List<Long> gameIds) {
        return eventRepository.findById(eventId)
                .map(event -> {
                    event.setLinkedGameIds(gameIds);
                    eventRepository.save(event);
                    eventProducer.sendGameActivation(eventId, gameIds);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/events/{id}/registrations")
    public List<RegistrationDto> getEventRegistrations(@PathVariable Long id) {
        return registrationRepository.findByEventId(id).stream()
                .map(r -> new RegistrationDto(r.getId(), r.getEventId(), r.getUserId(), r.getStatus()))
                .collect(Collectors.toList());
    }
}