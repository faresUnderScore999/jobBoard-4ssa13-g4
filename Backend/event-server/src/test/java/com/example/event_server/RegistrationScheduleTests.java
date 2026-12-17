package com.example.event_server;

import com.example.event_server.controller.RegistrationController;
import com.example.event_server.dto.RegistrationDto;
import com.example.event_server.entity.Event;
import com.example.event_server.entity.EventType;
import com.example.event_server.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RegistrationScheduleTests {
    @Autowired RegistrationController registrations;
    @Autowired EventRepository events;
    @Autowired EventTypeRepository types;
    @Autowired ScheduleChangeRepository changes;

    @Test
    void recordsScheduleChangesForEachRegistrationState() {
        EventType type = new EventType();
        type.setName("Workshop");
        Event event = new Event();
        event.setEventType(types.save(type));
        event.setTitle("Painting");
        event.setLocation("Studio");
        event.setStartAt(LocalDateTime.parse("2027-05-01T10:00"));
        event.setCapacity(10);
        Long eventId = events.save(event).getId();
        var registration = registrations.create(new RegistrationDto(null, eventId, "child-1", "PENDING")).getBody();
        assertNotNull(registration);
        Long id = registration.id();
        registrations.update(id, new RegistrationDto(null, eventId, "child-1", "CONFIRMED"));
        registrations.update(id, new RegistrationDto(null, eventId, "child-1", "CANCELLED"));
        registrations.delete(id);
        var messages = changes.findAll().stream().map(change -> change.message())
                .filter(message -> message.registrationId().equals(id.toString()))
                .sorted(java.util.Comparator.comparingLong(message -> Long.parseLong(message.revision())))
                .toList();
        assertEquals(java.util.List.of("PENDING", "CONFIRMED", "CANCELLED", "DELETED"),
                messages.stream().map(message -> message.status()).toList());
        assertEquals("child-1", messages.getFirst().childId());
        assertEquals("Painting", messages.getFirst().title());
        assertEquals("2027-05-01T10:00", messages.getFirst().startAt());
    }
}
