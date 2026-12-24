package com.example.event_server.controller;

import com.example.event_server.dto.RegistrationDto;
import com.example.event_server.entity.Event;
import com.example.event_server.entity.Registration;
import com.example.event_server.entity.ScheduleChange;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.RegistrationRepository;
import com.example.event_server.repository.ScheduleChangeRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/events/registrations")
public class RegistrationController {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final ScheduleChangeRepository changes;
    private final ZoneId zone;

    public RegistrationController(RegistrationRepository registrationRepository, EventRepository eventRepository,
                                  ScheduleChangeRepository changes,
                                  @Value("${events.time-zone:Africa/Tunis}") ZoneId zone) {
        this.zone = zone;
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.changes = changes;
    }

    private static RegistrationDto toDto(Registration r) {
        return new RegistrationDto(r.getId(), r.getEventId(), r.getUserId(), r.getStatus());
    }

    @GetMapping
    public List<RegistrationDto> list() {
        return registrationRepository.findAll().stream().map(RegistrationController::toDto).toList();
    }

    @GetMapping("/me")
    public List<RegistrationDto> mine(JwtAuthenticationToken caller) {
        return registrationRepository.findByUserIdOrderByIdDesc(caller.getToken().getSubject())
                .stream().map(RegistrationController::toDto).toList();
    }

    @GetMapping("/{id}")
    public RegistrationDto getById(@PathVariable Long id, JwtAuthenticationToken caller) {
        boolean staff = caller.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_admin") || a.getAuthority().equals("ROLE_specialist"));
        var registration = staff ? registrationRepository.findById(id)
                : registrationRepository.findByIdAndUserId(id, caller.getToken().getSubject());
        return registration.map(RegistrationController::toDto)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @Transactional
    @PostMapping("/me")
    public ResponseEntity<RegistrationDto> registerMe(@RequestBody RegistrationDto request,
                                                       JwtAuthenticationToken caller) {
        if (request.eventId() == null || request.eventId() <= 0 || request.id() != null
                || request.userId() != null || request.status() != null) {
            throw new ResponseStatusException(BAD_REQUEST, "Provide only a positive eventId");
        }
        String owner = caller.getToken().getSubject();
        Event event = eventRepository.lockForRegistration(request.eventId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Event not found"));
        if (!event.getStartAt().isAfter(LocalDateTime.now(zone))) {
            throw new ResponseStatusException(CONFLICT, "Event has already started");
        }
        if (registrationRepository.countActive(event.getId(), owner) > 0) {
            throw new ResponseStatusException(CONFLICT, "Already registered");
        }
        if (registrationRepository.countActive(event.getId(), null) >= event.getCapacity()) {
            throw new ResponseStatusException(CONFLICT, "Event is full");
        }
        return saveRegistration(event, owner, "PENDING");
    }

    @Transactional
    @DeleteMapping("/me/{id}")
    public ResponseEntity<Void> cancelMine(@PathVariable Long id, JwtAuthenticationToken caller) {
        Registration registration = registrationRepository.findByIdAndUserId(id, caller.getToken().getSubject())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!"CANCELLED".equals(registration.getStatus())) {
            registration.setStatus("CANCELLED");
            changes.save(new ScheduleChange(registration, false));
        }
        return ResponseEntity.noContent().build();
    }

    @Transactional
    @PostMapping
    public ResponseEntity<RegistrationDto> create(@RequestBody RegistrationDto dto) {
        Event event = eventRepository.findById(dto.eventId())
                .orElseThrow(() -> new RuntimeException("Event not found"));
        return saveRegistration(event, dto.userId(), dto.status());
    }

    private ResponseEntity<RegistrationDto> saveRegistration(Event event, String userId, String status) {
        Registration r = new Registration();
        r.setEvent(event);
        r.setEventId(event.getId());
        r.setUserId(userId);
        r.setStatus(status);
        Registration saved = registrationRepository.save(r);
        changes.save(new ScheduleChange(saved, false));
        return ResponseEntity.created(URI.create("/events/registrations/" + saved.getId()))
                .body(toDto(saved));
    }

    @Transactional
    @PutMapping("/{id}")
    public ResponseEntity<RegistrationDto> update(@PathVariable Long id, @RequestBody RegistrationDto dto) {
        return registrationRepository.findById(id)
                .map(r -> {
                    if (dto.eventId() != null) {
                        Event event = eventRepository.findById(dto.eventId())
                                .orElseThrow(() -> new RuntimeException("Event not found"));
                        r.setEvent(event);
                        r.setEventId(dto.eventId());
                    }
                    r.setUserId(dto.userId());
                    r.setStatus(dto.status());
                    Registration saved = registrationRepository.save(r);
                    changes.save(new ScheduleChange(saved, false));
                    return ResponseEntity.ok(toDto(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Registration registration = registrationRepository.findById(id).orElse(null);
        if (registration == null) {
            return ResponseEntity.notFound().build();
        }
        changes.save(new ScheduleChange(registration, true));
        registrationRepository.delete(registration);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/events/{eventId}")
    public List<RegistrationDto> getByEvent(@PathVariable Long eventId) {
        return registrationRepository.findByEventId(eventId).stream()
                .map(RegistrationController::toDto)
                .toList();
    }
}
