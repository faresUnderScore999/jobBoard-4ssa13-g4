package com.example.event_server.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "event_schedule_outbox")
public class ScheduleChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long registrationId;
    private Long eventId;
    private String childId;
    private String title;
    private String location;
    private String startAt;
    private String status;

    protected ScheduleChange() {}

    public ScheduleChange(Registration registration, boolean deleted) {
        Event event = registration.getEvent();
        registrationId = registration.getId();
        eventId = event.getId();
        childId = registration.getUserId();
        title = event.getTitle();
        location = event.getLocation();
        startAt = event.getStartAt().toString();
        status = deleted ? "DELETED" : registration.getStatus();
    }

    // Send IDs as strings so JavaScript retains the full PostgreSQL bigint precision.
    public Message message() {
        return new Message(id.toString(), registrationId.toString(), eventId.toString(),
                childId, title, location, startAt, status);
    }

    public record Message(String revision, String registrationId, String eventId,
                          String childId, String title, String location, String startAt, String status) {}
}
