package com.example.event_server.dto;

public record CourseAssignedMessage(Long assignmentId, Long courseId, Long childId) {
    public boolean valid() {
        return assignmentId != null && assignmentId > 0
                && courseId != null && courseId > 0
                && childId != null && childId > 0;
    }
}
