package com.example.event_server.service;

import com.example.event_server.client.CourseClient;
import com.example.event_server.client.ScheduleClient;
import com.example.event_server.dto.EventDto;
import com.example.event_server.repository.EventRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@Service
public class EventIntegrationService {
    private final EventRepository events;
    private final ScheduleClient schedules;
    private final CourseClient courses;
    private final ZoneId zone;
    private final TransactionTemplate transactions;

    public EventIntegrationService(EventRepository events, ScheduleClient schedules, CourseClient courses,
                                   @Value("${events.time-zone:Africa/Tunis}") ZoneId zone,
                                   TransactionTemplate transactions) {
        this.events = events;
        this.schedules = schedules;
        this.courses = courses;
        this.zone = zone;
        this.transactions = transactions;
    }

    public List<EventDto> recommend(String childId) {
        List<ScheduleClient.Entry> schedule;
        try {
            schedule = schedules.getSchedule(childId);
        } catch (FeignException ex) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Schedule unavailable", ex);
        }
        if (schedule == null) throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Empty schedule response");

        // Schedule timestamps are UTC instants. Events store local wall-clock times.
        var busy = schedule.stream().map(ScheduleClient.Entry::startAt)
                .filter(Objects::nonNull).map(time -> LocalDateTime.ofInstant(time, zone))
                .collect(Collectors.toSet());
        return events.findAvailable(childId, LocalDateTime.now(zone)).stream()
                .filter(e -> !busy.contains(e.getStartAt()))
                .map(e -> new EventDto(e.getId(), e.getTitle(), e.getStartAt(), e.getLocation(),
                        e.getCapacity(), e.getEventTypeId(), e.getLinkedGameIds()))
                .toList();
    }

    public record LinkedCourses(Long eventId, String eventTitle, List<Long> linkedCourseIds) {}

    public LinkedCourses link(Long eventId, Long courseId) {
        if (!events.existsById(eventId)) throw new ResponseStatusException(NOT_FOUND, "Event not found");
        try {
            var course = courses.findById(courseId);
            if (course == null || !courseId.equals(course.id())) {
                throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Invalid course response");
            }
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(NOT_FOUND, "Course not found", ex);
        } catch (FeignException ex) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Course service unavailable", ex);
        }

        // Start the write transaction only after the remote validation completes.
        try {
            return transactions.execute(status -> {
                var event = events.findById(eventId)
                        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Event not found"));
                if (!event.getLinkedCourseIds().add(courseId)) {
                    throw new ResponseStatusException(CONFLICT, "Course already linked");
                }
                return new LinkedCourses(eventId, event.getTitle(), event.getLinkedCourseIds().stream().sorted().toList());
            });
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(CONFLICT, "Course link conflicts with an existing record", ex);
        }
    }
}
