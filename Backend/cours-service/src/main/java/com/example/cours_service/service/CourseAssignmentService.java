package com.example.cours_service.service;

import com.example.cours_service.dto.CourseAssignmentRequest;
import com.example.cours_service.dto.CourseAssignmentResponse;
import java.util.List;

public interface CourseAssignmentService {

    List<CourseAssignmentResponse> findAll();

    List<CourseAssignmentResponse> findByCourseId(Long courseId);

    List<CourseAssignmentResponse> findByChildId(Long childId);

    CourseAssignmentResponse findById(Long id);

    CourseAssignmentResponse create(CourseAssignmentRequest request);

    CourseAssignmentResponse update(Long id, CourseAssignmentRequest request);

    void delete(Long id);
}
