package com.example.cours_service.service.impl;

import com.example.cours_service.domain.CourseAssignment;
import com.example.cours_service.dto.CourseAssignmentRequest;
import com.example.cours_service.dto.CourseAssignmentResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.messaging.EventPublisher;
import com.example.cours_service.repository.CourseAssignmentRepository;
import com.example.cours_service.service.CourseAssignmentService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CourseAssignmentServiceImpl implements CourseAssignmentService {

    private final CourseAssignmentRepository repository;
    private final IdGenerator idGenerator;
    private final EventPublisher eventPublisher;

    public CourseAssignmentServiceImpl(CourseAssignmentRepository repository, IdGenerator idGenerator,
                                       EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<CourseAssignmentResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<CourseAssignmentResponse> findByCourseId(Long courseId) {
        return repository.findByCourseId(courseId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<CourseAssignmentResponse> findByChildId(Long childId) {
        return repository.findByChildId(childId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public CourseAssignmentResponse findById(Long id) {
        CourseAssignment assignment = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CourseAssignment not found with id " + id));
        return toResponse(assignment);
    }

    @Override
    public CourseAssignmentResponse create(CourseAssignmentRequest request) {
        CourseAssignment assignment = new CourseAssignment();
        assignment.setId(idGenerator.nextId("course_assignments"));
        assignment.setCourseId(request.getCourseId());
        assignment.setChildId(request.getChildId());
        assignment.setStatus(request.getStatus());
        assignment.setProgress(request.getProgress());
        CourseAssignment saved = repository.save(assignment);
        var response = toResponse(saved);
        response.setPublication(eventPublisher.publishCourseAssigned(saved));
        return response;
    }

    @Override
    public CourseAssignmentResponse update(Long id, CourseAssignmentRequest request) {
        CourseAssignment assignment = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CourseAssignment not found with id " + id));
        assignment.setCourseId(request.getCourseId());
        assignment.setChildId(request.getChildId());
        assignment.setStatus(request.getStatus());
        assignment.setProgress(request.getProgress());
        return toResponse(repository.save(assignment));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("CourseAssignment not found with id " + id);
        }
        repository.deleteById(id);
    }

    private CourseAssignmentResponse toResponse(CourseAssignment assignment) {
        CourseAssignmentResponse response = new CourseAssignmentResponse();
        response.setId(assignment.getId());
        response.setCourseId(assignment.getCourseId());
        response.setChildId(assignment.getChildId());
        response.setStatus(assignment.getStatus());
        response.setProgress(assignment.getProgress());
        return response;
    }
}
