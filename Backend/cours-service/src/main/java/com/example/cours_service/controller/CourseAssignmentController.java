package com.example.cours_service.controller;

import com.example.cours_service.dto.CourseAssignmentRequest;
import com.example.cours_service.dto.CourseAssignmentResponse;
import com.example.cours_service.service.CourseAssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/cours/course-assignments")
public class CourseAssignmentController {

    private final CourseAssignmentService courseAssignmentService;

    public CourseAssignmentController(CourseAssignmentService courseAssignmentService) {
        this.courseAssignmentService = courseAssignmentService;
    }

    @GetMapping
    public ResponseEntity<List<CourseAssignmentResponse>> findAll() {
        return ResponseEntity.ok(courseAssignmentService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CourseAssignmentResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(courseAssignmentService.findById(id));
    }

    @GetMapping("/by-course")
    public ResponseEntity<List<CourseAssignmentResponse>> findByCourseId(@RequestParam Long courseId) {
        return ResponseEntity.ok(courseAssignmentService.findByCourseId(courseId));
    }

    @GetMapping("/by-child")
    public ResponseEntity<List<CourseAssignmentResponse>> findByChildId(@RequestParam Long childId) {
        return ResponseEntity.ok(courseAssignmentService.findByChildId(childId));
    }

    @PostMapping
    public ResponseEntity<CourseAssignmentResponse> create(@Valid @RequestBody CourseAssignmentRequest request) {
        CourseAssignmentResponse created = courseAssignmentService.create(request);
        return ResponseEntity.created(URI.create("/cours/course-assignments/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CourseAssignmentResponse> update(@PathVariable Long id, @Valid @RequestBody CourseAssignmentRequest request) {
        return ResponseEntity.ok(courseAssignmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseAssignmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
