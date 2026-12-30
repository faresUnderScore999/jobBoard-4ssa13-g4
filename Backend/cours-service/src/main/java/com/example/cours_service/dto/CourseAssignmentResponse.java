package com.example.cours_service.dto;

import com.example.cours_service.messaging.EventPublisher.Publication;

public class CourseAssignmentResponse {
    private Publication publication;

    public Publication getPublication() { return publication; }
    public void setPublication(Publication publication) { this.publication = publication; }


    private Long id;
    private Long courseId;
    private Long childId;
    private String status;
    private int progress;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public Long getChildId() {
        return childId;
    }

    public void setChildId(Long childId) {
        this.childId = childId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }
}
