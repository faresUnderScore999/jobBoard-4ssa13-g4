package com.example.cours_service.service.impl;

import com.example.cours_service.domain.Course;
import com.example.cours_service.dto.CourseRequest;
import com.example.cours_service.dto.CourseResponse;
import com.example.cours_service.exception.ResourceNotFoundException;
import com.example.cours_service.repository.CourseRepository;
import com.example.cours_service.service.CourseService;
import com.example.cours_service.service.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CourseServiceImpl implements CourseService {

    private final CourseRepository repository;
    private final IdGenerator idGenerator;

    public CourseServiceImpl(CourseRepository repository, IdGenerator idGenerator) {
        this.repository = repository;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<CourseResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public CourseResponse findById(Long id) {
        Course course = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
        return toResponse(course);
    }

    @Override
    public CourseResponse create(CourseRequest request) {
        Course course = new Course();
        course.setId(idGenerator.nextId("courses"));
        course.setTitle(request.getTitle());
        course.setCategory(request.getCategory());
        course.setLevel(request.getLevel());
        course.setAgeMin(request.getAgeMin());
        course.setAgeMax(request.getAgeMax());
        course.setResourceIds(request.getResourceIds());
        return toResponse(repository.save(course));
    }

    @Override
    public CourseResponse update(Long id, CourseRequest request) {
        Course course = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
        course.setTitle(request.getTitle());
        course.setCategory(request.getCategory());
        course.setLevel(request.getLevel());
        course.setAgeMin(request.getAgeMin());
        course.setAgeMax(request.getAgeMax());
        course.setResourceIds(request.getResourceIds());
        return toResponse(repository.save(course));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Course not found with id " + id);
        }
        repository.deleteById(id);
    }

    private CourseResponse toResponse(Course course) {
        CourseResponse response = new CourseResponse();
        response.setId(course.getId());
        response.setTitle(course.getTitle());
        response.setCategory(course.getCategory());
        response.setLevel(course.getLevel());
        response.setAgeMin(course.getAgeMin());
        response.setAgeMax(course.getAgeMax());
        response.setResourceIds(course.getResourceIds());
        return response;
    }
}
