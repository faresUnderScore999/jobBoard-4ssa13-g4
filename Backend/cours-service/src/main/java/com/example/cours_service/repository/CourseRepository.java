package com.example.cours_service.repository;

import com.example.cours_service.domain.Course;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CourseRepository extends MongoRepository<Course, Long> {
}
