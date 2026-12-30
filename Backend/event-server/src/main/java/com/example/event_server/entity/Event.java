package com.example.event_server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "events")
public class Event {
    @Column(name = "course_assignment_id", unique = true, updatable = false)
    private Long courseAssignmentId;

    @Column(name = "assigned_child_id", updatable = false)
    private Long assignedChildId;

    public Long getCourseAssignmentId() { return courseAssignmentId; }
    public Long getAssignedChildId() { return assignedChildId; }

    public void linkAssignment(Long assignmentId, Long childId, Long courseId) {
        courseAssignmentId = assignmentId;
        assignedChildId = childId;
        linkedCourseIds.add(courseId);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private int capacity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_type_id", nullable = false)
    private EventType eventType;

    @Column(name = "event_type_id", insertable = false, updatable = false)
    private Long eventTypeId;

    @ElementCollection
    @JoinTable(name = "event_linked_games",
           joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "game_id")
    private List<Long> linkedGameIds;

    @ElementCollection(fetch = FetchType.EAGER)
    @org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SUBSELECT)
    @CollectionTable(name = "event_linked_courses", joinColumns = @JoinColumn(name = "event_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "course_id"}))
    @Column(name = "course_id", nullable = false)
    private Set<Long> linkedCourseIds = new LinkedHashSet<>();

    public boolean hasActivityPack() {
        return linkedGameIds != null && !linkedGameIds.isEmpty() && !linkedCourseIds.isEmpty();
    }

    public Set<Long> getLinkedCourseIds() {
        return linkedCourseIds;
    }

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Registration> registrations;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public Long getEventTypeId() {
        return eventTypeId;
    }

    public void setEventTypeId(Long eventTypeId) {
        this.eventTypeId = eventTypeId;
    }

    public List<Long> getLinkedGameIds() {
        return linkedGameIds;
    }

    public void setLinkedGameIds(List<Long> linkedGameIds) {
        this.linkedGameIds = linkedGameIds;
    }

    public List<Registration> getRegistrations() {
        return registrations;
    }

    public void setRegistrations(List<Registration> registrations) {
        this.registrations = registrations;
    }
}