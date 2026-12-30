package com.example.event_server.service;

import com.example.event_server.dto.CourseAssignedMessage;
import com.example.event_server.entity.Event;
import com.example.event_server.entity.EventType;
import com.example.event_server.repository.EventRepository;
import com.example.event_server.repository.EventTypeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class CourseAssignmentEventService {
    private static final String TYPE = "Course assignment";
    private final EventRepository events;
    private final EventTypeRepository types;
    private final ZoneId zone;

    public CourseAssignmentEventService(EventRepository events, EventTypeRepository types,
                                        @Value("${events.time-zone:Africa/Tunis}") ZoneId zone) {
        this.events = events;
        this.types = types;
        this.zone = zone;
    }

    @Transactional
    public void record(CourseAssignedMessage message) {
        // The unique database constraint also guards concurrent deliveries.
        if (events.existsByCourseAssignmentId(message.assignmentId())) return;

        Event event = new Event();
        event.linkAssignment(message.assignmentId(), message.childId(), message.courseId());
        event.setEventType(types.findFirstByNameOrderByIdAsc(TYPE).orElseGet(this::createType));
        event.setTitle("Course assigned #" + message.courseId());
        event.setStartAt(LocalDateTime.now(zone));
        event.setLocation("Online");
        event.setCapacity(1);
        events.save(event);
    }

    private EventType createType() {
        EventType type = new EventType();
        type.setName(TYPE);
        return types.save(type);
    }
}
