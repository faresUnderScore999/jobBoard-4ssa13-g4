package com.example.game_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "cours-service")
public interface CourseClient {
    record Course(Long id, String title, String category, String level, int ageMin, int ageMax) {}

    @GetMapping("/cours/courses")
    List<Course> courses();
}
