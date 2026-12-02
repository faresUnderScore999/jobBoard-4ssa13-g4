package com.example.cours_service.repository;

import com.example.cours_service.domain.CourseAssignment;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface CourseAssignmentRepository extends MongoRepository<CourseAssignment, Long> {
    List<CourseAssignment> findByCourseId(Long courseId);
    List<CourseAssignment> findByChildId(Long childId);
}
